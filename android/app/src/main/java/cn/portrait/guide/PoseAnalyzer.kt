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
import java.util.Locale

internal data class Observation(val joints: List<Joint>, val step: Step, val stats: String, val started: Long)

internal class PoseAnalyzer(
    private val context: Context,
    target: Features?,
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
            val aspect: Float = bitmap.width.toFloat() / bitmap.height
            val input: MPImage = BitmapImageBuilder(bitmap).build()
            val before: Long = SystemClock.elapsedRealtime()
            val joints: List<Joint> = try {
                video.detectForVideo(input, timeMs).points()
            } finally {
                input.close()
            }
            val cost: Long = SystemClock.elapsedRealtime() - before
            val step: Step = guide?.update(measure(joints, aspect), timeMs) ?: Step(0, "点击左上角选择右手扶腰参考图", 0)
            // 平滑仅用于显示，遮挡和离框立即清除，动作判断使用原始观测。
            previous = joints.mapIndexed { i, joint ->
                val old: Joint? = previous.getOrNull(i)
                if (old == null || !old.visible || !joint.visible) joint
                else Joint(0.35f * old.x + 0.65f * joint.x, 0.35f * old.y + 0.65f * joint.y, true)
            }
            fun mark(i: Int): String = if (joints.getOrNull(i)?.visible == true) "✓" else "–"
            val stats: String = String.format(Locale.ROOT, "%.1f FPS   %d ms", fps, cost) +
                "\n右肩 ${mark(12)}   右髋 ${mark(24)}\n右腕 ${mark(16)}   右肘 ${mark(14)}\n左腕 ${mark(15)}"
            publish(Observation(previous, step, stats, started))
        } finally {
            image.close()
        }
    }

    fun close() {
        model?.close()
    }
}
