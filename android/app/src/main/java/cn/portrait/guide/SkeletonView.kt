package cn.portrait.guide

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import kotlin.math.min

// Live analysis already shares PreviewView's viewport. Playback fits the recorded crop in the view.
internal class SkeletonProjection(width: Int, height: Int, aspect: Float, private val mirrored: Boolean) {
    val imageWidth: Float = min(width.toFloat(), height * aspect)
    val imageHeight: Float = imageWidth / aspect
    val left: Float = (width - imageWidth) / 2f
    val top: Float = (height - imageHeight) / 2f

    fun pixelX(joint: Joint): Float = left + (if (mirrored) 1f - joint.x else joint.x) * imageWidth
    fun pixelY(joint: Joint): Float = top + joint.y * imageHeight
}

class SkeletonView(context: Context, attrs: AttributeSet) : View(context, attrs) {
    private val pen: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2.5f * resources.displayMetrics.density
        strokeCap = Paint.Cap.ROUND
    }
    private val bones: List<Pair<Int, Int>> = listOf(
        11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16,
        11 to 23, 12 to 24, 23 to 24, 23 to 25, 25 to 27, 24 to 26, 26 to 28
    )
    internal var joints: List<Joint> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    internal var mirrored: Boolean = false
    internal var contentAspect: Float? = null

    override fun onDraw(canvas: Canvas) {
        if (joints.isEmpty() || width <= 0 || height <= 0) return
        val aspect: Float = contentAspect ?: (width.toFloat() / height)
        val projection: SkeletonProjection = SkeletonProjection(width, height, aspect, mirrored)
        val saved: Int = canvas.save()
        with(projection) {
            canvas.clipRect(left, top, left + imageWidth, top + imageHeight)
            drawSkeleton(canvas)
        }
        canvas.restoreToCount(saved)
    }

    private fun SkeletonProjection.drawSkeleton(canvas: Canvas) {
        pen.color = Color.rgb(79, 255, 184)
        for ((i, j) in bones) {
            val a: Joint = joints[i]
            val b: Joint = joints[j]
            if (a.visible && b.visible) canvas.drawLine(pixelX(a), pixelY(a), pixelX(b), pixelY(b), pen)
        }
        pen.color = Color.WHITE
        pen.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, resources.displayMetrics)
        for (i in 15..16) {
            val point: Joint = joints[i]
            if (!point.visible || point.x !in 0f..1f || point.y !in 0f..1f) continue
            pen.color = if (i == 16) Color.rgb(255, 207, 86) else Color.rgb(109, 215, 255)
            val padding: Float = min(pen.textSize, min(imageWidth, imageHeight) / 2f)
            val x: Float = pixelX(point).coerceIn(left + padding, left + (imageWidth - padding))
            val y: Float = (pixelY(point) - pen.textSize).coerceIn(top + padding, top + (imageHeight - padding))
            canvas.drawCircle(x, y, pen.textSize * 0.8f, pen)
            pen.color = Color.BLACK
            pen.textAlign = Paint.Align.CENTER
            canvas.drawText(if (i == 16) "右" else "左", x, y + pen.textSize * 0.36f, pen)
        }
        pen.color = Color.WHITE
        for (i in 11..28) {
            val joint: Joint = joints[i]
            if (joint.visible) canvas.drawCircle(pixelX(joint), pixelY(joint), pen.strokeWidth * 1.6f, pen)
        }
    }
}
