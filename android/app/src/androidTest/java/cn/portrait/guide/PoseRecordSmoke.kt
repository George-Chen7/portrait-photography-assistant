package cn.portrait.guide

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import java.io.File
import java.nio.file.Files
import java.util.UUID

class PoseRecordSmoke : Instrumentation() {
    private var lifecycleRuns: Int = 0
    private var verifyReference: Boolean = false

    override fun onCreate(arguments: Bundle) {
        super.onCreate(arguments)
        verifyReference = arguments.getString("verify_reference") == "true"
        lifecycleRuns = arguments.getString("lifecycle_runs", "0").toInt()
        require(lifecycleRuns in 0..100) { "lifecycle_runs 应为 0 到 100" }
        start()
    }

    override fun onStart() {
        runCameraSmoke()
        val directory: File = Files.createTempDirectory(targetContext.cacheDir.toPath(), "recording-smoke-").toFile()
        try {
            runRecordingSmoke(directory)
        } finally {
            check(directory.deleteRecursively()) { "测试记录目录未能清理" }
        }
        if (verifyReference) {
            val selected: Reference = checkNotNull(ReferenceStore(targetContext).load()) { "测试设备没有原有参考照" }
            val features: PoseFeatures = extractPoseFeatures(selected.frame)
            check(selected.frame.landmarks.count { it.world != null } == LANDMARK_COUNT)
            check(features.rightElbowAngle.imageDegrees != null && features.rightElbowAngle.worldDegrees != null)
            check(features.torsoTiltDegrees != null)
        }
        repeat(lifecycleRuns) { index ->
            val report: String = runCameraLifecycleSmoke()
            sendStatus(1, Bundle().apply {
                putInt("iteration", index + 1)
                putString("camera", report)
            })
        }
        finish(Activity.RESULT_OK, Bundle().apply {
            putString("result", "PASS camera crop/rotation/mirror, disk round-trip, single and comparative replay, invalid/empty/truncated/version; original reference verified=$verifyReference")
        })
    }

    private fun runRecordingSmoke(directory: File) {
        val store: PoseRecordStore = PoseRecordStore(directory)
        val target: Features = Features(Offset2(0.1f, 0.1f), Offset2(0.35f, -0.35f), Offset2(-0.1f, -0.5f))
        check(store.start(GuidePolicy.FIXED, target).finish() == 0 && store.list().isEmpty())
        val writer: PoseRecordWriter = store.start(GuidePolicy.FIXED, target)
        val guide: MotionGuidance = MotionGuidance(target, GuidePolicy.FIXED)
        val first: Long = 912_000L
        val frames: List<PoseFrame> = (0L..1100L step 100L).map { sample(first + it) } +
            PoseFrame(first + 1200L, 960, 960, 90, PoseSource.FRONT_CAMERA, PoseStatus.INVALID, emptyList())
        frames.forEach { pose ->
            val features: PoseFeatures = extractPoseFeatures(pose)
            writer.append(pose, if (pose.status == PoseStatus.DETECTED) 12L else null, guide.update(pose, features))
        }
        check(writer.finish() == frames.size)
        val file: File = store.list().single()
        val id: UUID = UUID.fromString(file.nameWithoutExtension)
        val singleResults: MutableMap<GuidePolicy, ReplayStats> = linkedMapOf()
        val selected: List<PoseAction?> = GuidePolicy.entries.map { policy ->
            store.open(id).use { reader ->
                check(reader.header.target == target && reader.header.model == POSE_MODEL_ID)
                val computed: MotionGuidance = MotionGuidance(reader.header.target, policy)
                val metrics: ReplayMetrics = ReplayMetrics()
                var firstAction: PoseAction? = null
                for ((index: Int, source: PoseFrame) in frames.withIndex()) {
                    val restored: RecordedFrame = checkNotNull(reader.next())
                    check(restored.pose == source.copy(timeMs = source.timeMs - first))
                    check(restored.inferenceMs == if (index == frames.lastIndex) null else 12L)
                    val features: PoseFeatures = extractPoseFeatures(restored.pose)
                    val output: GuideOutput = computed.update(restored.pose, features)
                    if (index == 0) firstAction = output.selected?.action
                    val totals: ReplayStats = metrics.add(restored, features, output)
                    if (index == frames.lastIndex) {
                        check(output.state == GuideState.INTERRUPTED && totals.frames == frames.size)
                        check(totals.averageInferenceMs == 12.0 && totals.valid == frames.size - 1)
                        singleResults[policy] = totals
                    }
                }
                check(reader.next() == null)
                firstAction
            }
        }
        check(selected == listOf(PoseAction.WRIST, PoseAction.ELBOW, PoseAction.WRIST))
        val comparison: ReplayComparison = store.open(id).use { checkNotNull(compareRecording(it) { false }) }
        check(comparison.results == singleResults)
        check("P50 12 ms · P95 12 ms" in comparison.describe())
        check(comparison.inferenceSamples == 12 && comparison.medianMs == 12L && comparison.p95Ms == 12L)
        check(comparison.differingCommandFrames == 1)
        val firstDifference: CommandDifference = checkNotNull(comparison.firstDifference)
        check(firstDifference.timeMs == 400L)
        check(firstDifference.frames.map { it.output.command?.action } == selected)
        check(store.open(id).use { compareRecording(it) { true } } == null)
        val lines: List<String> = file.readLines()
        file.writeText(lines.dropLast(1).joinToString("\n", postfix = "\n"))
        expectCorrupt {
            store.open(id).use { compareRecording(it) { false } }
        }
        file.writeText(lines.first().replace("\"version\":1", "\"version\":999") + "\n")
        expectCorrupt { store.open(id).close() }
    }

    private fun expectCorrupt(read: () -> Unit) {
        try {
            read()
            error("损坏或不兼容的姿态记录被接受")
        } catch (error: InvalidPoseRecording) {
            check(!error.message.isNullOrBlank())
        }
    }

    private fun sample(time: Long): PoseFrame {
        val positions: Map<Int, Pair<Float, Float>> = mapOf(
            11 to (0.6f to 0.3f), 12 to (0.4f to 0.3f), 13 to (0.64f to 0.5f),
            14 to (0.50f to 0.44f), 15 to (0.64f to 0.90f), 16 to (0.54f to 0.66f),
            23 to (0.6f to 0.7f), 24 to (0.4f to 0.7f)
        )
        val joints: List<LandmarkSample> = (0 until LANDMARK_COUNT).map { index ->
            val (x: Float, y: Float) = positions[index] ?: (0.5f to 0.5f)
            LandmarkSample(index, x, y, Vec3(x - 0.5f, y - 0.5f, 0.02f * index),
                0.92f, 0.94f, 0.93f, 0.94f)
        }
        return PoseFrame(time, 960, 960, 90, PoseSource.FRONT_CAMERA, PoseStatus.DETECTED, joints)
    }
}
