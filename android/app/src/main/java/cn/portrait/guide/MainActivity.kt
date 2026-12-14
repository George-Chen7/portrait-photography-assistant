package cn.portrait.guide

import android.Manifest
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import java.io.IOException
import java.util.Locale
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val ui: Executor by lazy { ContextCompat.getMainExecutor(this) }
    private lateinit var preview: PreviewView
    private lateinit var overlay: SkeletonView
    private lateinit var hint: TextView
    private lateinit var shutter: Button
    private lateinit var flip: Button
    private lateinit var photo: Button
    private lateinit var provider: ProcessCameraProvider
    private lateinit var capture: ImageCapture
    private var analysis: ImageAnalysis? = null
    private var analyzer: PoseAnalyzer? = null
    private var generation: Int = 0
    private var lens: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private lateinit var referenceButton: ImageButton
    private lateinit var stats: TextView
    private lateinit var steps: TextView
    private lateinit var speech: SpokenGuide
    private var reference: Reference? = null
    private var running: Boolean = false
    private var lastStats: Long = 0L
    private val store: ReferenceStore by lazy { ReferenceStore(applicationContext) }
    private val stalled: Runnable = Runnable {
        clearGuide()
        hint.text = "等待相机画面"
    }
    private val picker: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) readReference { store.importPhoto(uri) }
        }

    private val permissions: Array<String> = if (Build.VERSION.SDK_INT < 29) {
        arrayOf(Manifest.permission.CAMERA, Manifest.permission.WRITE_EXTERNAL_STORAGE)
    } else arrayOf(Manifest.permission.CAMERA)

    private val request: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (authorized()) startCamera() else hint.text = "请在系统设置中授权后重新打开"
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.camera)
        preview = findViewById(R.id.preview)
        overlay = findViewById(R.id.skeleton)
        hint = findViewById(R.id.hint)
        shutter = findViewById(R.id.shutter)
        flip = findViewById(R.id.flip)
        photo = findViewById(R.id.photo)
        referenceButton = findViewById(R.id.reference)
        stats = findViewById(R.id.stats)
        steps = findViewById(R.id.steps)
        speech = SpokenGuide(this, findViewById(R.id.sound))
        findViewById<Button>(R.id.bones).setOnClickListener { button ->
            overlay.visibility = if (overlay.visibility == View.VISIBLE) View.INVISIBLE else View.VISIBLE
            (button as Button).text = if (overlay.visibility == View.VISIBLE) "骨架 ✓" else "骨架"
        }
        findViewById<Button>(R.id.debug).setOnClickListener {
            stats.visibility = if (stats.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        referenceButton.setOnClickListener {
            val selected: Reference? = reference
            if (selected == null) picker.launch("image/*") else showReference(selected)
        }
        readReference(store::load)
        shutter.setOnClickListener { shoot() }
        flip.setOnClickListener {
            lens = opposite()
            bindLens()
        }
        if (authorized()) startCamera() else request.launch(permissions)
    }

    private fun readReference(load: () -> Reference?) {
        referenceButton.isEnabled = false
        worker.execute {
            val result: Reference? = try {
                load()
            } catch (error: IOException) {
                reportImportError(error)
                return@execute
            } catch (error: IllegalArgumentException) {
                reportImportError(error)
                return@execute
            } catch (error: SecurityException) {
                reportImportError(error)
                return@execute
            }
            ui.execute {
                if (!isDestroyed) {
                    referenceButton.isEnabled = true
                    reference = result
                    if (result != null) {
                        referenceButton.setImageBitmap(result.image)
                        if (::provider.isInitialized && running && preview.isLaidOut) bindLens()
                    }
                }
            }
        }
    }

    private fun reportImportError(error: Exception) {
        ui.execute {
            if (!isDestroyed) {
                referenceButton.isEnabled = true
                Toast.makeText(this, error.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showReference(selected: Reference) {
        val copy: Bitmap = selected.image.copy(Bitmap.Config.ARGB_8888, true)
        val canvas: Canvas = Canvas(copy)
        val paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 255, 175)
            strokeWidth = copy.width * 0.006f
            strokeCap = Paint.Cap.ROUND
        }
        for ((i, j) in listOf(12 to 14, 14 to 16, 11 to 13, 13 to 15, 12 to 24, 11 to 23)) {
            val a: Joint = selected.points[i]
            val b: Joint = selected.points[j]
            if (!a.visible || !b.visible) continue
            canvas.drawLine(a.x * copy.width, a.y * copy.height, b.x * copy.width, b.y * copy.height, paint)
        }
        val image: ImageView = ImageView(this).apply {
            setImageBitmap(copy)
            adjustViewBounds = true
            maxHeight = resources.displayMetrics.heightPixels / 2
        }
        AlertDialog.Builder(this).setTitle("参考动作 · 右手扶腰").setView(image)
            .setPositiveButton("继续取景", null)
            .setNeutralButton("换参考图") { _, _ -> picker.launch("image/*") }.show()
    }

    private fun clearGuide() {
        hint.removeCallbacks(stalled)
        overlay.joints = emptyList()
        stats.text = ""
        steps.text = ""
        speech.reset()
    }

    private fun display(frame: Observation) {
        hint.removeCallbacks(stalled)
        hint.postDelayed(stalled, 750L)
        overlay.joints = frame.joints
        if (hint.text != frame.output.message) hint.text = frame.output.message
        if (stats.visibility == View.VISIBLE && frame.started - lastStats >= 1200L) {
            val marks: String = listOf("右肩" to 12, "右髋" to 24, "右腕" to 16, "右肘" to 14, "左腕" to 15)
                .joinToString("  ") { (part, index) ->
                    "$part ${if (frame.pose.landmarks.getOrNull(index)?.visible == true) "✓" else "–"}"
                }
            stats.text = String.format(Locale.ROOT, "%.1f FPS   %d ms", frame.fps, frame.inferenceMs) + "\n$marks"
            lastStats = frame.started
        }
        val progress: String = if (reference == null) "尚未选择参考图" else
            frame.output.differences.joinToString("   ") {
                "${when (it.satisfied) { true -> "✓"; false -> "○"; null -> "–" }} ${it.action.label}"
            } + "    稳定 ${frame.output.holdPercent}%"
        if (steps.text != progress) steps.text = progress
        if (reference != null) speech.observe(frame.output)
    }

    override fun onStart() {
        super.onStart()
        running = true
        if (::provider.isInitialized && authorized()) preview.post { if (running) bindLens() }
    }

    override fun onStop() {
        running = false
        releaseAnalysis()
        clearGuide()
        super.onStop()
    }

    private fun authorized(): Boolean = permissions.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun opposite(): CameraSelector = if (lens == CameraSelector.DEFAULT_BACK_CAMERA)
        CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

    private fun startCamera() {
        val future: ListenableFuture<ProcessCameraProvider> = ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (!isDestroyed) {
                provider = future.get()
                preview.post { if (running) bindLens() }
            }
        }, ui)
    }

    private fun releaseAnalysis() {
        generation++
        analysis?.clearAnalyzer()
        analyzer?.let { worker.execute(it::close) }
        analyzer = null
        analysis = null
    }

    private fun bindLens() {
        releaseAnalysis()
        provider.unbindAll()
        val current: Int = generation
        clearGuide()
        overlay.mirrored = lens == CameraSelector.DEFAULT_FRONT_CAMERA
        hint.text = "正在启动姿态识别"
        val stream: Preview = Preview.Builder().build()
        stream.surfaceProvider = preview.surfaceProvider
        capture = ImageCapture.Builder().build()
        val frames: ImageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build()
        val source: PoseSource = if (overlay.mirrored) PoseSource.FRONT_CAMERA else PoseSource.BACK_CAMERA
        val observer: PoseAnalyzer = PoseAnalyzer(applicationContext, reference?.target, source, GuidePolicy.FIXED) { observation ->
            ui.execute {
                if (current == generation && running && SystemClock.elapsedRealtime() - observation.started < 750L) {
                    display(observation)
                }
            }
        }
        analyzer = observer
        analysis = frames
        frames.setAnalyzer(worker, observer)
        val group: UseCaseGroup = UseCaseGroup.Builder()
            .setViewPort(checkNotNull(preview.viewPort) { "相机取景区域尚未完成布局" })
            .addUseCase(stream).addUseCase(capture).addUseCase(frames).build()
        provider.bindToLifecycle(this, lens, group)
        flip.isEnabled = provider.hasCamera(opposite())
        shutter.isEnabled = true
    }

    private fun shoot() {
        shutter.isEnabled = false
        flip.isEnabled = false
        val values: ContentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Portrait_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PortraitGuide")
        }
        val output: ImageCapture.OutputFileOptions = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        capture.takePicture(output, ui, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                val uri: Uri = checkNotNull(result.savedUri) { "MediaStore 未返回照片地址" }
                photo.isEnabled = true
                photo.setOnClickListener {
                    startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/jpeg")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                }
                finishShot("照片已保存")
            }

            override fun onError(error: ImageCaptureException) {
                finishShot("拍照失败（${error.imageCaptureError}）${error.message}")
            }
        })
    }

    private fun finishShot(message: String) {
        shutter.isEnabled = true
        flip.isEnabled = provider.hasCamera(opposite())
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        releaseAnalysis()
        speech.close()
        worker.shutdown()
        super.onDestroy()
    }
}
