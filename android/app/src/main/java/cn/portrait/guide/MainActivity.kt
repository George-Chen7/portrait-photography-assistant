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
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.Gravity
import android.widget.AdapterView
import android.widget.Button
import android.widget.CheckBox
import android.widget.Spinner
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
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID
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
    private lateinit var recordingStatus: TextView
    private lateinit var speech: SpokenGuide
    private var reference: Reference? = null
    private var running: Boolean = false
    private var lastStats: Long = 0L
    private var latest: Observation? = null
    private var policy: GuidePolicy = GuidePolicy.FIXED
    private var recordingActive: Boolean = false
    private var recordingPending: Boolean = false
    private val store: ReferenceStore by lazy { ReferenceStore(applicationContext) }
    private val records: PoseRecordStore by lazy { PoseRecordStore(File(filesDir, "pose-recordings")) }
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
        recordingStatus = findViewById(R.id.recording_status)
        speech = SpokenGuide(this, findViewById(R.id.sound))
        findViewById<Button>(R.id.bones).setOnClickListener { button ->
            overlay.visibility = if (overlay.visibility == View.VISIBLE) View.INVISIBLE else View.VISIBLE
            (button as Button).text = if (overlay.visibility == View.VISIBLE) "骨架 ✓" else "骨架"
        }
        findViewById<Button>(R.id.debug).setOnClickListener { showDeveloper() }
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

    private fun showDeveloper() {
        val content: View = layoutInflater.inflate(R.layout.developer, null)
        val advanced: CheckBox = content.findViewById(R.id.developer_stats)
        val policies: Spinner = content.findViewById(R.id.developer_policy)
        val record: Button = content.findViewById(R.id.developer_record)
        val history: Button = content.findViewById(R.id.developer_history)
        val dialog: AlertDialog = AlertDialog.Builder(this).setTitle(R.string.developer_title).setView(content)
            .setPositiveButton(android.R.string.ok, null).create()
        advanced.isChecked = stats.visibility == View.VISIBLE
        advanced.setOnCheckedChangeListener { _, checked ->
            stats.visibility = if (checked) View.VISIBLE else View.GONE
            if (checked) latest?.let(::displayStats)
        }
        policies.adapter = guidePolicyAdapter(this)
        policies.setSelection(policy.ordinal)
        policies.isEnabled = !recordingActive && !recordingPending
        policies.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, index: Int, id: Long) {
                val picked: GuidePolicy = GuidePolicy.entries[index]
                if (policy == picked || recordingActive || recordingPending) return
                policy = picked
                speech.reset()
                analyzer?.let { active -> worker.execute { active.setPolicy(picked) } }
            }

            override fun onNothingSelected(parent: AdapterView<*>): Unit = Unit
        }
        val alreadyRecording: Boolean = recordingActive
        record.setText(if (alreadyRecording) R.string.stop_pose_record else R.string.start_pose_record)
        record.isEnabled = analyzer != null && !recordingPending
        record.setOnClickListener {
            dialog.dismiss()
            if (alreadyRecording) requestRecordingStop() else requestRecordingStart()
        }
        history.isEnabled = !recordingActive && !recordingPending
        history.setOnClickListener {
            dialog.dismiss()
            showRecordHistory()
        }
        dialog.show()
        dialog.window?.setGravity(Gravity.BOTTOM)
    }

    private fun requestRecordingStart() {
        val active: PoseAnalyzer = analyzer ?: return
        if (recordingActive || recordingPending) return
        recordingPending = true
        worker.execute { active.startRecording(records) }
    }

    private fun requestRecordingStop() {
        val active: PoseAnalyzer = analyzer ?: return
        if (!recordingActive || recordingPending) return
        recordingPending = true
        worker.execute(active::stopRecording)
    }

    private fun showRecordHistory() {
        worker.execute {
            try {
                val sessions: List<File> = records.list()
                ui.execute show@{
                    if (!running || isDestroyed) return@show
                    if (sessions.isEmpty()) {
                        Toast.makeText(this, R.string.no_pose_records, Toast.LENGTH_SHORT).show()
                        return@show
                    }
                    val format: DateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM)
                    val labels: Array<String> = sessions.map { file ->
                        "${format.format(Date(file.lastModified()))} · ${file.nameWithoutExtension.take(8)}"
                    }.toTypedArray()
                    AlertDialog.Builder(this).setTitle(R.string.open_pose_records).setItems(labels) { _, index ->
                        val id: UUID = UUID.fromString(sessions[index].nameWithoutExtension)
                        startActivity(Intent(this, ReplayActivity::class.java).putExtra(EXTRA_RECORD_ID, id.toString()))
                    }.setNegativeButton(android.R.string.cancel, null).show()
                }
            } catch (error: IOException) {
                Log.e("PoseRecording", "event=recording_list_failed", error)
                ui.execute { if (running) Toast.makeText(this, error.message, Toast.LENGTH_LONG).show() }
            }
        }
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
        val joints: List<Joint> = selected.points
        for ((i, j) in listOf(12 to 14, 14 to 16, 11 to 13, 13 to 15, 12 to 24, 11 to 23)) {
            val a: Joint = joints[i]
            val b: Joint = joints[j]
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
        latest = null
        steps.text = ""
        speech.reset()
    }

    private fun display(frame: Observation) {
        hint.removeCallbacks(stalled)
        hint.postDelayed(stalled, 750L)
        overlay.joints = frame.joints
        latest = frame
        if (hint.text != frame.output.message) hint.text = frame.output.message
        if (stats.visibility == View.VISIBLE && frame.started - lastStats >= 1200L) {
            displayStats(frame)
        }
        val progress: String = if (reference == null) "尚未选择参考图" else
            frame.output.differences.joinToString("   ") {
                "${when (it.satisfied) { true -> "✓"; false -> "○"; null -> "–" }} ${it.action.label}"
            } + "    稳定 ${frame.output.holdPercent}%"
        if (steps.text != progress) steps.text = progress
        if (reference != null) speech.observe(frame.output)
    }

    private fun displayStats(frame: Observation) {
        stats.text = observationText(frame.pose, frame.features, frame.output, frame.fps, frame.inferenceMs)
        lastStats = frame.started
    }

    override fun onStart() {
        super.onStart()
        running = true
        if (::provider.isInitialized && authorized()) preview.post { if (running) bindLens() }
    }

    override fun onStop() {
        running = false
        releaseAnalysis()
        if (::provider.isInitialized) provider.unbindAll()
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
        recordingActive = false
        recordingPending = false
        if (::recordingStatus.isInitialized) recordingStatus.visibility = View.GONE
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
        val observer: PoseAnalyzer = PoseAnalyzer(applicationContext, reference?.target, source, policy, { update ->
            ui.execute {
                if (current == generation) {
                    recordingPending = false
                    recordingActive = update.active
                    recordingStatus.visibility = if (update.active) View.VISIBLE else View.GONE
                }
                if (running && !isDestroyed && (current == generation || !update.active)) {
                    Toast.makeText(this, update.message, Toast.LENGTH_SHORT).show()
                }
            }
        }, { problem ->
            ui.execute {
                if (current == generation && running) {
                    releaseAnalysis()
                    clearGuide()
                    hint.text = problem
                }
            }
        }) { observation ->
            ui.execute {
                if (current == generation && running && observation.policy == policy &&
                    SystemClock.elapsedRealtime() - observation.started < 750L) {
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
