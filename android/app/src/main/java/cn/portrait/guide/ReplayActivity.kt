package cn.portrait.guide

import android.app.AlertDialog
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.ComponentActivity
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

internal const val EXTRA_RECORD_ID: String = "cn.portrait.guide.RECORD_ID"

class ReplayActivity : ComponentActivity() {
    private val worker: ScheduledThreadPoolExecutor = ScheduledThreadPoolExecutor(1).apply {
        removeOnCancelPolicy = true
        setExecuteExistingDelayedTasksAfterShutdownPolicy(false)
    }
    private lateinit var recordId: UUID
    private lateinit var skeleton: SkeletonView
    private lateinit var detail: TextView
    private lateinit var summary: TextView
    private lateinit var caption: TextView
    private lateinit var metadata: TextView
    private lateinit var play: Button
    private lateinit var pause: Button
    private lateinit var picker: Spinner
    private var session: Playback? = null
    private var scheduled: ScheduledFuture<*>? = null
    private var playing: Boolean = false
    private var playOrigin: Long = 0L
    private var position: Long = 0L
    private var selectedPolicy: GuidePolicy? = null
    private var visiblePolicy: GuidePolicy? = null
    private var stopComparison: AtomicBoolean? = null
    private var comparisonProgress: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.replay)
        findViewById<Button>(R.id.back_to_camera).setOnClickListener { finish() }
        findViewById<Button>(R.id.replay_compare).setOnClickListener { startComparison() }
        skeleton = findViewById(R.id.replay_skeleton)
        detail = findViewById(R.id.replay_detail)
        summary = findViewById(R.id.replay_summary)
        caption = findViewById(R.id.replay_caption)
        metadata = findViewById(R.id.replay_metadata)
        play = findViewById(R.id.replay_play)
        pause = findViewById(R.id.replay_pause)
        picker = findViewById(R.id.replay_policy)
        val id: String = checkNotNull(intent.getStringExtra(EXTRA_RECORD_ID)) { "缺少回放会话编号" }
        recordId = UUID.fromString(id)
        picker.adapter = guidePolicyAdapter(this)
        picker.isEnabled = false
        play.setOnClickListener { worker.execute { perform(::startPlaying) } }
        pause.setOnClickListener { worker.execute(::pausePlaying) }
        findViewById<Button>(R.id.replay_restart).setOnClickListener {
            worker.execute { perform { openPlayback(selectedPolicy) } }
        }
        picker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, index: Int, id: Long) {
                val next: GuidePolicy = GuidePolicy.entries[index]
                if (visiblePolicy == null || next == visiblePolicy) return
                visiblePolicy = next
                worker.execute { perform { openPlayback(next) } }
            }

            override fun onNothingSelected(parent: AdapterView<*>): Unit = Unit
        }
        worker.execute { perform { openPlayback(null) } }
    }

    override fun onStop() {
        comparisonProgress?.cancel()
        worker.execute(::pausePlaying)
        super.onStop()
    }

    override fun onDestroy() {
        worker.execute { perform(::releasePlayback) }
        worker.shutdown()
        super.onDestroy()
    }

    private fun openPlayback(policy: GuidePolicy?) {
        releasePlayback()
        val store: PoseRecordStore = PoseRecordStore(File(filesDir, "pose-recordings"))
        val reader: PoseRecordReader = store.open(recordId)
        val chosen: GuidePolicy = policy ?: reader.header.policy
        selectedPolicy = chosen
        val playback: Playback = Playback(reader, chosen)
        session = playback
        position = 0L
        val header: RecordHeader = reader.header
        show {
            metadata.text = getString(R.string.replay_metadata_format, header.policy.label, header.parameters)
            visiblePolicy = chosen
            picker.setSelection(chosen.ordinal)
            picker.isEnabled = true
        }
        renderNext(playback)
    }

    private fun startComparison() {
        if (stopComparison != null) return
        val cancelled: AtomicBoolean = AtomicBoolean(false)
        stopComparison = cancelled
        comparisonProgress = AlertDialog.Builder(this).setMessage(R.string.replay_comparing)
            .setNegativeButton(android.R.string.cancel) { _, _ -> cancelled.set(true) }
            .setOnCancelListener { cancelled.set(true) }.show()
        worker.execute {
            pausePlaying()
            try {
                val store: PoseRecordStore = PoseRecordStore(File(filesDir, "pose-recordings"))
                val comparison: ReplayComparison? = store.open(recordId).use { compareRecording(it, cancelled::get) }
                show { finishComparison(cancelled, comparison?.describe(), R.string.replay_compare_result) }
            } catch (error: IOException) {
                Log.e("PoseReplay", "event=comparison_io_error", error)
                show { finishComparison(cancelled, error.message ?: getString(R.string.replay_error), R.string.replay_compare_error) }
            }
        }
    }

    private fun finishComparison(cancelled: AtomicBoolean, result: String?, title: Int) {
        comparisonProgress?.dismiss()
        comparisonProgress = null
        stopComparison = null
        if (cancelled.get() || result == null) return
        val content: ScrollView = ScrollView(this).apply {
            addView(TextView(this@ReplayActivity).apply {
                val padding: Int = (24f * resources.displayMetrics.density).toInt()
                setPadding(padding, 0, padding, padding)
                text = result
                setTextIsSelectable(true)
            })
        }
        AlertDialog.Builder(this).setTitle(title).setView(content).setPositiveButton(android.R.string.ok, null).show()
    }

    private fun releasePlayback() {
        pausePlaying()
        val old: Playback? = session
        session = null
        old?.close()
    }

    private fun renderNext(playback: Playback) {
        val frame: RecordedFrame = playback.take() ?: return
        val pose: PoseFrame = frame.pose
        val features: PoseFeatures = extractPoseFeatures(pose)
        val output: GuideOutput = playback.guide.update(pose, features)
        val stats: ReplayStats = playback.metrics.add(frame, features, output)
        val upcoming: RecordedFrame? = playback.peek()
        val done: Boolean = upcoming == null
        val advancing: Boolean = playing
        val text: String = observationText(pose, features, output, stats.fps, frame.inferenceMs)
        val totals: String = stats.describe()
        show {
            skeleton.mirrored = pose.mirrorPreview
            skeleton.contentAspect = pose.aspect
            skeleton.joints = pose.joints()
            caption.text = output.message
            detail.text = text
            summary.text = totals
            play.isEnabled = !done && !advancing
            pause.isEnabled = !done && advancing
        }
        if (upcoming != null && playing) scheduleNext(playback, upcoming.pose.timeMs)
        if (done) playing = false
    }

    private fun startPlaying() {
        val playback: Playback = session ?: return
        val upcoming: RecordedFrame = playback.peek() ?: return
        if (playing) return
        playing = true
        playOrigin = SystemClock.elapsedRealtime() - position
        show {
            play.isEnabled = false
            pause.isEnabled = true
        }
        scheduleNext(playback, upcoming.pose.timeMs)
    }

    private fun scheduleNext(playback: Playback, time: Long) {
        val delay: Long = (playOrigin + time - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        scheduled = worker.schedule({ perform { renderNext(playback) } }, delay, TimeUnit.MILLISECONDS)
    }

    private fun pausePlaying() {
        if (!playing) return
        playing = false
        position = SystemClock.elapsedRealtime() - playOrigin
        scheduled?.cancel(false)
        scheduled = null
        show {
            play.isEnabled = true
            pause.isEnabled = false
        }
    }

    private fun perform(action: () -> Unit) {
        try {
            action()
        } catch (error: IOException) {
            try {
                releasePlayback()
            } catch (close: IOException) {
                error.addSuppressed(close)
            }
            Log.e("PoseReplay", "event=replay_io_error", error)
            show {
                caption.text = error.message ?: getString(R.string.replay_error)
                skeleton.joints = emptyList()
                detail.text = ""
                summary.text = ""
                play.isEnabled = false
                pause.isEnabled = false
            }
        }
    }

    private fun show(action: () -> Unit) {
        runOnUiThread { if (!isDestroyed && !isFinishing) action() }
    }
}

private class Playback(private val reader: PoseRecordReader, policy: GuidePolicy) : AutoCloseable {
    val guide: MotionGuidance = MotionGuidance(reader.header.target, policy)
    val metrics: ReplayMetrics = ReplayMetrics()
    private var pending: RecordedFrame? = null

    fun peek(): RecordedFrame? {
        if (pending == null) pending = reader.next()
        return pending
    }

    fun take(): RecordedFrame? {
        val next: RecordedFrame? = peek()
        pending = null
        return next
    }

    override fun close(): Unit = reader.close()
}

internal fun guidePolicyAdapter(activity: ComponentActivity): ArrayAdapter<String> =
    ArrayAdapter(activity, android.R.layout.simple_spinner_item, GuidePolicy.entries.map(GuidePolicy::label)).apply {
        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
    }
