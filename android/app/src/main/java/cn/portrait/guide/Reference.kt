package cn.portrait.guide

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.AtomicFile
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

internal fun PoseLandmarkerResult.points(): List<Joint> = landmarks().firstOrNull().orEmpty().map {
    Joint(it.x(), it.y(), it.visibility().orElse(0f) >= 0.65f &&
        it.presence().orElse(0f) >= 0.65f && it.x() in 0f..1f && it.y() in 0f..1f)
}

internal fun detector(context: Context, mode: RunningMode): PoseLandmarker {
    val base: BaseOptions = BaseOptions.builder().setModelAssetPath("pose_lite.task").build()
    val options: PoseLandmarker.PoseLandmarkerOptions = PoseLandmarker.PoseLandmarkerOptions.builder()
        .setBaseOptions(base).setRunningMode(mode).build()
    return PoseLandmarker.createFromOptions(context, options)
}

internal data class Reference(val image: Bitmap, val points: List<Joint>, val target: Features)

internal class ReferenceStore(private val context: Context) {
    private val file: AtomicFile = AtomicFile(File(context.filesDir, "target.png"))

    fun load(): Reference? {
        if (!file.baseFile.exists()) return null
        val image: Bitmap = file.openRead().use { BitmapFactory.decodeStream(it) }
            ?: throw IOException("无法读取本地参考图，请重新选择")
        return extract(image)
    }

    private fun open(uri: Uri): InputStream = context.contentResolver.openInputStream(uri)
        ?: throw IOException("无法打开所选照片")

    fun importPhoto(uri: Uri): Reference {
        val options: BitmapFactory.Options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, options) }
        require(options.outMimeType in setOf("image/jpeg", "image/png")) { "请选择 JPEG 或 PNG 照片" }
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2000) options.inSampleSize *= 2
        val source: Bitmap = open(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("照片解码失败")
        val orientation: Int = open(uri).use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
        val rotation: Int = when (orientation) {
            0, 1 -> 0
            6 -> 90
            3 -> 180
            8 -> 270
            else -> throw IllegalArgumentException("请使用未镜像的照片")
        }
        val image: Bitmap = Bitmap.createBitmap(source, 0, 0, source.width, source.height,
            Matrix().apply { setRotate(rotation.toFloat()) }, true)
        val reference: Reference = extract(image)
        val output: FileOutputStream = file.startWrite()
        try {
            if (!image.compress(Bitmap.CompressFormat.PNG, 100, output)) throw IOException("参考图编码失败")
            file.finishWrite(output)
        } catch (error: IOException) {
            file.failWrite(output)
            throw error
        }
        return reference
    }

    private fun extract(image: Bitmap): Reference {
        val model: PoseLandmarker = detector(context, RunningMode.IMAGE)
        val points: List<Joint> = try {
            val input: MPImage = BitmapImageBuilder(image.copy(Bitmap.Config.ARGB_8888, false)).build()
            try {
                model.detect(input).points()
            } finally {
                input.close()
            }
        } finally {
            model.close()
        }
        val result: Measurement = measure(points, image.width.toFloat() / image.height)
        val target: Features = requireNotNull(result.pose) { "参考图需要调整：${result.problem}" }
        require(target.wrist.up in -0.15f..0.6f && target.wrist.out in -0.35f..0.55f &&
            target.elbow.out > 0.1f && target.left.up < 0f) { "请选择正面右手扶腰、右肘外展、左手下垂的照片" }
        return Reference(image, points, target)
    }
}
