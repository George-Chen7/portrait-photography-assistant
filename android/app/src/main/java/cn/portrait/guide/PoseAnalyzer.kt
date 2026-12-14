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
    val joints: List<Joint>, val step: Step, val pose: PoseFrame, val features: PoseFeatures,
    val fps: Float, val inferenceMs: Long?, val started: Long
)

internal class PoseAnalyzer(
    private val context: Context,
    target: Features?,
    private val source: PoseSource,
    private val publish: (Observation) -> Unit
) : ImageAnalysis.Analyzer {
    private var model: PoseLandmarker? = null
    private val guide: Guidance? = target?.let(::Guidance)
    private var previousMs: Long = -1L
    private var previous: List<Joint> = emptyList()
    private var fps: Float = 0f
    private var windowStart: Long = 0L
    private var frameCount: Int = 0

    override fun analyze(image: ImageProxy) {
        try {
            val started: Long = SystemClock.elapsedRealtime()
            val video: PoseLandmarker = model ?: detector(context, RunningMode.VIDEO).also { model = it }
            val timeMs: Long = image.imageInfo.timestamp / 1_000_000L
            if (timeMs <= previousMs) return
            val gap: Long = timeMs - previousMs
            if (previousMs < 0 || gap > 500L) {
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
            val rotation: Matrix = Matrix().apply { setRotate(image.imageInfo.rotationDegrees.toFloat()) }
            val bitmap: Bitmap = image.cropRect.let {
                Bitmap.createBitmap(image.toBitmap(), it.left, it.top, it.width(), it.height(), rotation, true)
            }
            val input: MPImage = BitmapImageBuilder(bitmap).build()
            val before: Long = SystemClock.elapsedRealtime()
            val frame: PoseFrame = try {
                video.detectForVideo(input, timeMs).poseFrame(
                    timeMs, bitmap.width, bitmap.height, image.imageInfo.rotationDegrees, source
                )
            } finally {
                input.close()
            }
            val cost: Long = SystemClock.elapsedRealtime() - before
            val joints: List<Joint> = frame.joints()
            val features: PoseFeatures = extractPoseFeatures(frame)
            val step: Step = guide?.update(features.armMeasurement(), timeMs) ?: Step(0, "点击左上角选择右手扶腰参考图", 0)
            // 平滑仅用于显示，遮挡和离框立即清除，动作判断使用原始观测。
            previous = joints.mapIndexed { i, joint ->
                val old: Joint? = previous.getOrNull(i)
                if (old == null || !old.visible || !joint.visible) joint
                else Joint(0.35f * old.x + 0.65f * joint.x, 0.35f * old.y + 0.65f * joint.y, true)
            }
            publish(Observation(previous, step, frame, features, fps, cost, started))
        } finally {
            image.close()
        }
    }

    fun close() {
        model?.close()
    }
}
