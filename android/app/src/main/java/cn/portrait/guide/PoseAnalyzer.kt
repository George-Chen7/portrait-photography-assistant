package cn.portrait.guide

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.MediaPipeException
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import java.io.IOException

internal data class Observation(
    val joints: List<Joint>, val output: GuideOutput, val pose: PoseFrame, val features: PoseFeatures,
    val fps: Float, val inferenceMs: Long?, val started: Long, val policy: GuidePolicy
)

internal data class RecordingUpdate(val active: Boolean, val message: String)

// Takes ownership of the full CameraX bitmap. An identity transform can return that same object.
internal fun uprightCrop(full: Bitmap, crop: Rect, rotation: Matrix): Bitmap {
    var result: Bitmap? = null
    try {
        result = Bitmap.createBitmap(full, crop.left, crop.top, crop.width(), crop.height(), rotation, true)
        return result
    } finally {
        if (result !== full) full.recycle()
    }
}

internal class PoseAnalyzer(
    private val context: Context,
    private val target: Features?,
    private val source: PoseSource,
    policy: GuidePolicy,
    private val recordingUpdate: (RecordingUpdate) -> Unit,
    private val analysisFailed: (String) -> Unit,
    private val publish: (Observation) -> Unit
) : ImageAnalysis.Analyzer {
    private var model: PoseLandmarker? = null
    private var guide: MotionGuidance = MotionGuidance(target, policy)
    private var policy: GuidePolicy = policy
    private var recording: PoseRecordWriter? = null
    private val rotationMatrix: Matrix = Matrix()
    private var closed: Boolean = false
    private var failed: Boolean = false
    private var previousCaptureMs: Long = -1L
    private var previousMs: Long = -1L
    private var previous: List<Joint> = emptyList()
    private var fps: Float = 0f
    private var windowStart: Long = 0L
    private var frameCount: Int = 0

    override fun analyze(image: ImageProxy) {
        val started: Long = SystemClock.elapsedRealtime()
        try {
            if (closed || failed) return
            val captureMs: Long = image.imageInfo.timestamp / 1_000_000L
            val invalidTime: Boolean = previousCaptureMs >= 0L && captureMs <= previousCaptureMs
            val timeMs: Long = when {
                previousCaptureMs < 0L -> 0L
                invalidTime -> previousMs + 1L
                else -> previousMs + (captureMs - previousCaptureMs)
            }
            previousCaptureMs = captureMs
            val gap: Long = timeMs - previousMs
            if (previousMs < 0 || gap > ArmRules.MAX_GAP_MS || invalidTime) {
                previous = emptyList()
                fps = 0f
                windowStart = started
                frameCount = 0
            } else {
                frameCount++
                val elapsed: Long = started - windowStart
                if (elapsed >= 1000L) {
                    fps = frameCount * 1000f / elapsed
                    windowStart = started
                    frameCount = 0
                }
            }
            previousMs = timeMs
            val rotationDegrees: Int = image.imageInfo.rotationDegrees
            if (invalidTime) {
                publishFrame(invalidFrame(image, timeMs), null, started)
                return
            }
            val video: PoseLandmarker = model ?: detector(context, RunningMode.VIDEO).also { model = it }
            rotationMatrix.setRotate(rotationDegrees.toFloat())
            val bitmap: Bitmap = uprightCrop(image.toBitmap(), image.cropRect, rotationMatrix)
            val width: Int = bitmap.width
            val height: Int = bitmap.height
            val input: MPImage = BitmapImageBuilder(bitmap).build()
            val before: Long = SystemClock.elapsedRealtime()
            val result: PoseLandmarkerResult
            val cost: Long
            try {
                result = video.detectForVideo(input, timeMs)
                cost = SystemClock.elapsedRealtime() - before
            } finally {
                input.close()
            }
            val frame: PoseFrame = result.poseFrame(timeMs, width, height, rotationDegrees, source)
            publishFrame(frame, cost, started)
        } catch (error: MediaPipeException) {
            failed = true
            publishFrame(invalidFrame(image, previousMs.coerceAtLeast(0L)), null, started)
            stopRecording()
            Log.e("PoseAnalyzer", "event=mediapipe_analysis_failed", error)
            analysisFailed("姿态识别已停止（${error.statusCode}），翻转镜头或重新打开取景后再试")
        } finally {
            image.close()
        }
    }

    private fun invalidFrame(image: ImageProxy, timeMs: Long): PoseFrame {
        val rotation: Int = image.imageInfo.rotationDegrees
        val quarterTurn: Boolean = rotation % 180 != 0
        val width: Int = if (quarterTurn) image.cropRect.height() else image.cropRect.width()
        val height: Int = if (quarterTurn) image.cropRect.width() else image.cropRect.height()
        return PoseFrame(timeMs, width, height, rotation, source, PoseStatus.INVALID, emptyList())
    }

    private fun publishFrame(frame: PoseFrame, cost: Long?, started: Long) {
        val features: PoseFeatures = extractPoseFeatures(frame)
        val output: GuideOutput = guide.update(frame, features)
        writeRecord(frame, cost, output)
        // Smoothing is only for display. Hidden joints disappear immediately.
        previous = frame.joints().mapIndexed { i, joint ->
            val old: Joint? = previous.getOrNull(i)
            if (old == null || !old.visible || !joint.visible) joint
            else Joint(0.35f * old.x + 0.65f * joint.x, 0.35f * old.y + 0.65f * joint.y, true)
        }
        publish(Observation(previous, output, frame, features, fps, cost, started, policy))
    }

    fun setPolicy(next: GuidePolicy) {
        check(recording == null) { "请先结束当前姿态记录" }
        policy = next
        guide = MotionGuidance(target, policy)
    }

    fun startRecording(store: PoseRecordStore) {
        check(recording == null) { "姿态记录已开启" }
        if (closed || failed) {
            recordingUpdate(RecordingUpdate(false, "姿态识别已停止，恢复分析后可记录"))
            return
        }
        try {
            recording = store.start(policy, target)
            guide = MotionGuidance(target, policy)
            recordingUpdate(RecordingUpdate(true, "正在记录骨架数据"))
        } catch (error: IOException) {
            reportRecordingError(error)
        }
    }

    fun stopRecording() {
        val writer: PoseRecordWriter = recording ?: return
        recording = null
        try {
            val count: Int = writer.finish()
            val message: String = if (count == 0) "未收到分析帧，本次记录为空" else "已保存 $count 帧姿态记录"
            recordingUpdate(RecordingUpdate(false, message))
        } catch (error: IOException) {
            reportRecordingError(error)
        }
    }

    private fun writeRecord(frame: PoseFrame, cost: Long?, output: GuideOutput) {
        val writer: PoseRecordWriter = recording ?: return
        if (!writer.canAppend(frame)) {
            stopRecording()
            return
        }
        try {
            writer.append(frame, cost, output)
        } catch (error: IOException) {
            recording = null
            writer.discardAfter(error)
            reportRecordingError(error)
        }
    }

    private fun reportRecordingError(error: IOException) {
        Log.e("PoseRecording", "event=recording_io_error", error)
        recordingUpdate(RecordingUpdate(false, error.message ?: "姿态记录文件操作失败"))
    }

    fun close() {
        if (closed) return
        closed = true
        stopRecording()
        model?.close()
        model = null
    }
}
