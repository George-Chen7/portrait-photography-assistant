package cn.portrait.guide

import android.Manifest
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.widget.ProgressBar
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraInfoUnavailableException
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
import com.google.mediapipe.framework.MediaPipeException
import java.io.File
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import java.util.concurrent.ExecutionException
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
    private lateinit var savingIndicator: View
    private lateinit var flip: Button
    private lateinit var photo: Button
    private lateinit var provider: ProcessCameraProvider
    private var capture: ImageCapture? = null
    private var saving: Boolean = false
    private var loadingReference: Boolean = false
    private var canFlip: Boolean = false
    private var lastPhoto: Uri? = null
    private var analysis: ImageAnalysis? = null
    private var analyzer: PoseAnalyzer? = null
    private var generation: Int = 0
    private var lens: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private lateinit var referenceButton: ImageButton
    private lateinit var stats: TextView
    private lateinit var stability: ProgressBar
    private lateinit var steps: TextView
    private lateinit var recordingStatus: TextView
    private lateinit var speech: SpokenGuide
    private var reference: Reference? = null
    private var running: Boolean = false
    internal val lastDisplayedFrameMs: Long? get() = latest?.started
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
            if (authorized()) ensureCamera() else {
                hint.text = "点这里前往设置，允许相机权限"
                hint.setOnClickListener {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.camera)
        preview = findViewById(R.id.preview)
        overlay = findViewById(R.id.skeleton)
        hint = findViewById(R.id.hint)
        shutter = findViewById(R.id.shutter)
        savingIndicator = findViewById(R.id.saving_photo)
        flip = findViewById(R.id.flip)
        photo = findViewById(R.id.photo)
        referenceButton = findViewById(R.id.reference)
        stats = findViewById(R.id.stats)
        stability = findViewById(R.id.stability)
        steps = findViewById(R.id.steps)
        recordingStatus = findViewById(R.id.recording_status)
        if (savedInstanceState?.getBoolean("front_camera") == true) lens = CameraSelector.DEFAULT_FRONT_CAMERA
        lastPhoto = savedInstanceState?.getString("last_photo")?.let(Uri::parse)
        photo.isEnabled = lastPhoto != null
        photo.setOnClickListener { openPhoto() }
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
        if (!authorized()) request.launch(permissions)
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
                clearGuide()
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
        loadingReference = true
        updateCaptureControls()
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
            } catch (error: MediaPipeException) {
                reportImportError(error)
                return@execute
            }
            ui.execute {
                if (!isDestroyed) {
                    loadingReference = false
                    reference = result
                    if (result != null) {
                        referenceButton.setImageBitmap(result.image)
                        if (::provider.isInitialized && running && preview.isLaidOut) bindLens()
                    }
                    updateCaptureControls()
                }
            }
        }
    }

    private fun reportImportError(error: Exception) {
        Log.w("PortraitReference", "event=reference_load_failed")
        ui.execute {
            if (!isDestroyed) {
                loadingReference = false
                updateCaptureControls()
                val message: String = if (error is MediaPipeException) "无法分析参考图，请重新选择照片"
                    else error.message ?: "无法读取参考照片"
                if (running) AlertDialog.Builder(this).setTitle("无法使用参考照").setMessage(message)
                    .setPositiveButton(android.R.string.ok, null).show()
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
        stability.visibility = View.INVISIBLE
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
        val holding: Boolean = frame.output.state == GuideState.HOLDING
        stability.visibility = if (holding || frame.output.state == GuideState.READY) View.VISIBLE else View.INVISIBLE
        stability.progress = frame.output.holdPercent
        val progress: String = when (frame.output.state) {
            GuideState.NO_TARGET -> "正面站立 · 右手扶腰 · 左手垂下"
            GuideState.HOLDING -> "动作已到位 · 保持稳定 ${frame.output.holdPercent}%"
            GuideState.READY -> "姿势稳定 · 按下快门拍照"
            else -> frame.output.differences.joinToString("   ") {
                "${when (it.satisfied) { true -> "✓"; false -> "○"; null -> "–" }} ${it.action.label}"
            }
        }
        if (steps.text != progress) steps.text = progress
        if (reference != null && hasWindowFocus()) speech.observe(frame.output)
    }

    private fun displayStats(frame: Observation) {
        stats.text = observationText(frame.pose, frame.features, frame.output, frame.fps, frame.inferenceMs)
        lastStats = frame.started
    }

    override fun onStart() {
        super.onStart()
        running = true
        if (authorized()) ensureCamera()
    }

    private var startingCamera: Boolean = false

    private fun ensureCamera() {
        hint.setOnClickListener(null)
        hint.isClickable = false
        if (startingCamera || analysis != null) return
        if (::provider.isInitialized) {
            preview.post { if (running && analysis == null) bindLens() }
        } else {
            startingCamera = true
            startCamera()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && ::speech.isInitialized) speech.reset()
    }

    override fun onStop() {
        running = false
        capture = null
        canFlip = false
        updateCaptureControls()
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
            startingCamera = false
            if (!isDestroyed) {
                try {
                    provider = future.get()
                    preview.post { if (running && analysis == null) bindLens() }
                } catch (error: ExecutionException) {
                    reportCameraFailure(error)
                } catch (error: InterruptedException) {
                    Thread.currentThread().interrupt()
                    reportCameraFailure(error)
                }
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
        capture = null
        canFlip = false
        updateCaptureControls()
        val still: ImageCapture = ImageCapture.Builder().build()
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
            .addUseCase(stream).addUseCase(still).addUseCase(frames).build()
        try {
            provider.bindToLifecycle(this, lens, group)
            canFlip = provider.hasCamera(opposite())
            capture = still
            updateCaptureControls()
        } catch (error: CameraInfoUnavailableException) {
            reportCameraFailure(error)
        } catch (error: IllegalArgumentException) {
            reportCameraFailure(error)
        }
    }

    private fun reportCameraFailure(error: Exception) {
        releaseAnalysis()
        if (::provider.isInitialized) provider.unbindAll()
        capture = null
        canFlip = false
        updateCaptureControls()
        Log.e("PortraitCamera", "event=camera_start_failed", error)
        hint.text = "无法启动相机，请退出后重新打开应用"
    }

    private fun updateCaptureControls() {
        shutter.isEnabled = capture != null && !saving && !loadingReference
        shutter.alpha = if (shutter.isEnabled) 1f else 0.35f
        savingIndicator.visibility = if (saving) View.VISIBLE else View.GONE
        flip.isEnabled = canFlip && !saving
        referenceButton.isEnabled = !saving && !loadingReference
        shutter.contentDescription = if (saving) "正在保存照片" else "拍照"
    }

    private fun shoot() {
        val active: ImageCapture = capture ?: return
        if (saving || loadingReference) return
        saving = true
        updateCaptureControls()
        val values: ContentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Portrait_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PortraitGuide")
        }
        val output: ImageCapture.OutputFileOptions = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        active.takePicture(output, ui, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                val uri: Uri? = result.savedUri
                if (uri == null) {
                    Log.e("PortraitCamera", "event=missing_photo_uri")
                    finishShot("无法取得照片地址，请在相册中查看")
                    return
                }
                lastPhoto = uri
                photo.isEnabled = true
                photo.text = "查看新照"
                finishShot("照片已保存")
            }

            override fun onError(error: ImageCaptureException) {
                finishShot("拍照失败（${error.imageCaptureError}）${error.message}")
            }
        })
    }

    private fun finishShot(message: String) {
        saving = false
        if (isDestroyed) return
        updateCaptureControls()
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
    }

    private fun openPhoto() {
        val uri: Uri = lastPhoto ?: return
        try {
            startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/jpeg")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (error: ActivityNotFoundException) {
            Log.w("PortraitCamera", "event=no_photo_viewer", error)
            Toast.makeText(this, "没有可打开照片的应用，请从系统相册查看", Toast.LENGTH_LONG).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("front_camera", lens == CameraSelector.DEFAULT_FRONT_CAMERA)
        outState.putString("last_photo", lastPhoto?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        releaseAnalysis()
        speech.close()
        worker.shutdown()
        super.onDestroy()
    }
}
