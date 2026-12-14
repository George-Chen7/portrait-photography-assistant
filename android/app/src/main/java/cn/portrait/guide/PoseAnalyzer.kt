package cn.portrait.guide

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

internal data class Observation(
    val joints: List<Joint>, val output: GuideOutput, val pose: PoseFrame, val features: PoseFeatures,
    val fps: Float, val inferenceMs: Long?, val started: Long
)

internal class PoseAnalyzer(
    private val context: Context,
    target: Features?,
    private val source: PoseSource,
    policy: GuidePolicy,
    private val publish: (Observation) -> Unit
) : ImageAnalysis.Analyzer {
    private var model: PoseLandmarker? = null
    private var guide: MotionGuidance = MotionGuidance(target, policy)
    private var previousCaptureMs: Long = -1L
    private var previousMs: Long = -1L
    private var previous: List<Joint> = emptyList()
    private var fps: Float = 0f
    private var windowStart: Long = 0L
    private var frameCount: Int = 0

    override fun analyze(image: ImageProxy) {
        try {
            val started: Long = SystemClock.elapsedRealtime()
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
            val rotation: Matrix = Matrix().apply { setRotate(rotationDegrees.toFloat()) }
            if (invalidTime) {
                val quarterTurn: Boolean = rotationDegrees % 180 != 0
                val width: Int = if (quarterTurn) image.cropRect.height() else image.cropRect.width()
                val height: Int = if (quarterTurn) image.cropRect.width() else image.cropRect.height()
                publishFrame(PoseFrame(timeMs, width, height, rotationDegrees, source, PoseStatus.INVALID, emptyList()), null, started)
                return
            }
            val video: PoseLandmarker = model ?: detector(context, RunningMode.VIDEO).also { model = it }
            val bitmap: Bitmap = image.cropRect.let {
                Bitmap.createBitmap(image.toBitmap(), it.left, it.top, it.width(), it.height(), rotation, true)
            }
            val input: MPImage = BitmapImageBuilder(bitmap).build()
            val before: Long = SystemClock.elapsedRealtime()
            val frame: PoseFrame = try {
                video.detectForVideo(input, timeMs).poseFrame(
                    timeMs, bitmap.width, bitmap.height, rotationDegrees, source
                )
            } finally {
                input.close()
            }
            publishFrame(frame, SystemClock.elapsedRealtime() - before, started)
        } finally {
            image.close()
        }
    }

    private fun publishFrame(frame: PoseFrame, cost: Long?, started: Long) {
        val features: PoseFeatures = extractPoseFeatures(frame)
        val output: GuideOutput = guide.update(frame, features)
        // Smoothing is only for display. Hidden joints disappear immediately.
        previous = frame.joints().mapIndexed { i, joint ->
            val old: Joint? = previous.getOrNull(i)
            if (old == null || !old.visible || !joint.visible) joint
            else Joint(0.35f * old.x + 0.65f * joint.x, 0.35f * old.y + 0.65f * joint.y, true)
        }
        publish(Observation(previous, output, frame, features, fps, cost, started))
    }

    fun close() {
        model?.close()
    }
}
