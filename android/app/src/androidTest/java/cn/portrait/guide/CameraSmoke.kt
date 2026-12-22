package cn.portrait.guide

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Rect

internal fun runCameraSmoke() {
    val corners: List<Pair<Int, Int>> = listOf(0 to 0, 1 to 0, 2 to 1, 0 to 2)
    for ((turn, corner) in corners.withIndex()) {
        val source: Bitmap = Bitmap.createBitmap(6, 4, Bitmap.Config.ARGB_8888)
        source.setPixel(2, 1, Color.RED)
        val rotation: Matrix = Matrix().apply { setRotate(turn * 90f) }
        val crop: Bitmap = uprightCrop(source, Rect(2, 1, 5, 3), rotation)
        try {
            check(source.isRecycled)
            check(crop.width == if (turn % 2 == 0) 3 else 2)
            check(crop.height == if (turn % 2 == 0) 2 else 3)
            check(crop.getPixel(corner.first, corner.second) == Color.RED) { "crop rotation=$turn" }
        } finally {
            crop.recycle()
        }
    }
    val full: Bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
    val identity: Bitmap = uprightCrop(full, Rect(0, 0, 4, 4), Matrix())
    check(!identity.isRecycled)
    identity.recycle()

    val wrist: Joint = Joint(0.25f, 0.75f, true)
    val back: SkeletonProjection = SkeletonProjection(400, 800, 0.5f, false)
    val front: SkeletonProjection = SkeletonProjection(400, 800, 0.5f, true)
    check(back.pixelX(wrist) == 100f && front.pixelX(wrist) == 300f)
    check(back.pixelY(wrist) == 600f && front.pixelY(wrist) == 600f)
    val wide: SkeletonProjection = SkeletonProjection(400, 800, 2f, false)
    check(wide.pixelX(wrist) == 100f && wide.pixelY(wrist) == 450f)
    val tall: SkeletonProjection = SkeletonProjection(800, 400, 0.5f, true)
    check(tall.pixelX(wrist) == 450f && tall.pixelY(wrist) == 300f)
}
