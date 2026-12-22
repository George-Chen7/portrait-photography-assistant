package cn.portrait.guide

import java.io.File
import java.nio.file.Files
import kotlin.math.abs
import org.json.JSONObject

internal val target: Features = Features(Offset2(0.2f, 0.1f), Offset2(0.40f, -0.35f), Offset2(-0.1f, -0.6f))

internal fun frame(
    time: Long, wrist: Float, elbow: Float, wristConfidence: Float, width: Int, height: Int, scale: Float
): PoseFrame {
    val positions: Map<Int, Pair<Float, Float>> = mapOf(
        11 to (0.1f to -0.2f), 12 to (-0.1f to -0.2f),
        13 to (0.12f to -0.06f), 14 to (-0.1f - 0.4f * elbow to -0.06f),
        15 to (0.14f to 0.44f), 16 to (-0.1f - 0.4f * wrist to 0.16f),
        23 to (0.1f to 0.2f), 24 to (-0.1f to 0.2f),
        25 to (0.1f to 0.31f), 26 to (-0.1f to 0.31f),
        27 to (0.13f to 0.45f), 28 to (-0.14f to 0.45f)
    )
    val samples: List<LandmarkSample> = (0 until LANDMARK_COUNT).map { index ->
        val at: Pair<Float, Float> = positions[index] ?: (0f to 0f)
        val probability: Float = if (index == 16) wristConfidence else 0.96f
        LandmarkSample(index, 0.5f + at.first * scale * height / width, 0.5f + at.second * scale,
            Vec3(at.first, at.second, if (index == 16) 0.1f else 0f),
            probability, probability, probability, probability)
    }
    return PoseFrame(time, width, height, 0, PoseSource.BACK_CAMERA, PoseStatus.DETECTED, samples)
}

private fun feed(guide: MotionGuidance, time: Long, wrist: Float, elbow: Float): GuideOutput {
    val sample: PoseFrame = frame(time, wrist, elbow, 0.96f, 800, 800, 1f)
    return guide.update(sample, extractPoseFeatures(sample))
}

private fun verifyPolicySwitching() {
    val chosen: List<PoseAction?> = GuidePolicy.entries.map {
        feed(MotionGuidance(target, it), 0, -0.3f, -0.20f).selected?.action
    }
    check(chosen == listOf(PoseAction.WRIST, PoseAction.ELBOW, PoseAction.WRIST)) { chosen }
    val dynamics: MotionGuidance = MotionGuidance(target, GuidePolicy.DYNAMIC)
    feed(dynamics, 0, -0.32f, -0.12f)
    check(feed(dynamics, 100, 0.2f, -0.12f).selected?.action == PoseAction.ELBOW)
    check(feed(dynamics, 200, -0.15f, -0.12f).selected?.action == PoseAction.WRIST)
    check(feed(dynamics, 300, 0.2f, 0.4f).state == GuideState.HOLDING)
}

private fun verifyTrends() {
    for (interval: Long in listOf(33L, 100L, 200L)) {
        val guide: MotionGuidance = MotionGuidance(target, GuidePolicy.DYNAMIC)
        val approach: List<GuideOutput> = (0L..1200L step interval).map {
            feed(guide, it, -0.50f + it * 0.00028f, -0.15f)
        }
        check(approach.last().trend == MotionTrend.APPROACHING) { "approaching at ${interval}ms: ${approach.last().trend}" }
        check(approach.filter { it.trend == MotionTrend.APPROACHING }.none { it.command != null })
        val away: List<GuideOutput> = (1200L + interval..2600L step interval).map {
            feed(guide, it, -0.17f - (it - 1200L) * 0.00018f, -0.15f)
        }
        check(away.last().trend == MotionTrend.AWAY) { "away at ${interval}ms: ${away.last().trend}" }
    }
    val still: MotionGuidance = MotionGuidance(target, GuidePolicy.DYNAMIC)
    val commands: List<GuideCommand> = (0L..4300L step 100L).mapNotNull { feed(still, it, -0.3f, 0.4f).command }
    check(commands.size == 2 && commands.first() == commands.last())
    val wavering: MotionGuidance = MotionGuidance(target, GuidePolicy.DYNAMIC)
    val tremor: List<GuideOutput> = (0L..900L step 100L).map { feed(wavering, it, if (it % 200 == 0L) -0.24f else -0.32f, 0.4f) }
    check(tremor.last().trend == MotionTrend.WAVERING)
    check(tremor.filter { it.trend == MotionTrend.WAVERING }.none { it.command != null })
    val reversal: MotionGuidance = MotionGuidance(target, GuidePolicy.DYNAMIC)
    val initial: List<GuideCommand> = (0L..600L step 100L).mapNotNull { feed(reversal, it, -0.3f, 0.4f).command }
    check(initial.single().direction == Movement.PERSON_RIGHT)
    check((700L..2500L step 100L).mapNotNull { feed(reversal, it, 0.75f, 0.4f).command }.isEmpty())
    check((2600L..2900L step 100L).mapNotNull { feed(reversal, it, 0.75f, 0.4f).command }.single().direction == Movement.PERSON_LEFT)
}

private fun verifyReadiness() {
    val states: List<List<GuideState>> = GuidePolicy.entries.map { policy ->
        val guide: MotionGuidance = MotionGuidance(target, policy)
        check(feed(guide, 0, -0.30f, 0.4f).state != GuideState.READY)
        check(feed(guide, 100, 0.2f, 0.4f).state == GuideState.HOLDING)
        check(feed(guide, 200, 0.45f, 0.4f).state != GuideState.READY)
        val hold: List<GuideState> = (300L..1200L step 100L).map { feed(guide, it, 0.2f, 0.4f).state }
        check(hold.first() == GuideState.HOLDING && hold.last() == GuideState.READY)
        check(feed(guide, 1300, 0.45f, 0.4f).holdPercent == 0)
        for (time: Long in 1400L..1800L step 100L) feed(guide, time, 0.2f, 0.4f)
        val occluded: PoseFrame = frame(1900, 0.2f, 0.4f, 0.1f, 800, 800, 1f)
        val unseen: GuideOutput = guide.update(occluded, extractPoseFeatures(occluded))
        check(unseen.state == GuideState.UNRELIABLE && unseen.holdPercent == 0 && unseen.command == null)
        check(feed(guide, 2000, 0.2f, 0.4f).holdPercent == 0)
        check(feed(guide, 2700, 0.2f, 0.4f).state == GuideState.INTERRUPTED)
        check(feed(guide, 2700, 0.2f, 0.4f).state == GuideState.INTERRUPTED)
        check(feed(guide, 2800, 0.2f, 0.4f).holdPercent == 0)
        val gone: PoseFrame = occluded.copy(timeMs = 2900, status = PoseStatus.NO_PERSON, landmarks = emptyList())
        check(guide.update(gone, extractPoseFeatures(gone)).state == GuideState.NO_PERSON)
        hold
    }
    check(states.distinct().size == 1)
}

private fun verifyConfirmationAfterSuppression() {
    val guide: MotionGuidance = MotionGuidance(target, GuidePolicy.DYNAMIC)
    val approaching: List<GuideOutput> = (0L..600L step 100L).map { time ->
        feed(guide, time, -0.62f + time * 0.00035f, 0.4f)
    }
    check(approaching.last().state == GuideState.CHECKING && approaching.none { it.command != null })
    val still: List<Pair<Long, GuideOutput>> = (700L..2200L step 100L).map { time ->
        time to feed(guide, time, -0.41f, 0.4f)
    }
    val resumed: Long = still.first { (_, output) -> output.state != GuideState.CHECKING }.first
    val issued: Long = still.first { (_, output) -> output.command != null }.first
    check(issued - resumed >= GuideParameters.CONFIRM_MS) {
        "confirmation must start after approaching: resumed=$resumed issued=$issued"
    }
}

private fun verifyBatch() {
    val directory: File = Files.createTempDirectory(File("build").toPath(), "batch-").toFile()
    val store: PoseRecordStore = PoseRecordStore(directory)
    for (interval: Long in listOf(50L, 100L, 200L, 400L)) {
        val writer: PoseRecordWriter = store.start(GuidePolicy.FIXED, target)
        val guide: MotionGuidance = MotionGuidance(target, GuidePolicy.FIXED)
        for (ms: Long in 0L..4800L step interval) {
            val confidence: Float = if (ms == 2400L) 0.1f else 0.96f
            val wrist: Float = if (ms < 800L || ms >= 4400L) -0.4f else 0.2f
            val sample: PoseFrame = frame(ms, wrist, 0.4f, confidence, 800, 800, 1f)
            writer.append(sample, null, guide.update(sample, extractPoseFeatures(sample)))
        }
        check(writer.finish() == (4800L / interval + 1).toInt())
    }
    val rows: List<JSONObject> = batchReports(directory)
    check(rows.size == 4 * GuidePolicy.entries.size)
    for (row: JSONObject in rows) {
        val count: Int = row.getInt("frames")
        check(row.getLong("first_ready_ms") == if (count == 13) 2000L else 1600L) { row }
        check(row.getInt("ready_entries") == 2 && row.getInt("ready_transitions") == 4) { row }
        check(row.getDouble("unobservable_fraction") == 1.0 / count)
        check(row.isNull("inference_p95_ms"))
    }
    println("PASS batch: 4 synthetic recordings x 3 policies, 50/100/200/400ms, occlusion and recovery. Inputs: $directory")
}

fun main() {
    verifyBatch()
    check(armReferenceProblem(target) == null)
    check(armReferenceProblem(target.copy(wrist = Offset2(0.7f, 0.1f))) == "右手需要放在腰侧")
    check(armReferenceProblem(target.copy(elbow = Offset2(0.05f, -0.35f))) == "右肘需要向外打开")
    check(armReferenceProblem(target.copy(left = Offset2(-0.1f, 0.1f))) == "左手需要垂在身侧")
    val portrait: PoseFeatures = extractPoseFeatures(frame(0, 0.24f, 0.41f, 0.96f, 720, 1280, 0.75f))
    val landscape: PoseFeatures = extractPoseFeatures(frame(0, 0.24f, 0.41f, 0.96f, 1280, 720, 1f))
    check(checkNotNull(portrait.rightWrist).value.distance(checkNotNull(landscape.rightWrist).value) < 1e-5f)
    check(abs(checkNotNull(portrait.rightElbowAngle.imageDegrees) -
        checkNotNull(landscape.rightElbowAngle.imageDegrees)) < 0.001f)
    check(portrait.rightElbowAngle.worldDegrees != portrait.rightElbowAngle.imageDegrees)
    check(portrait.rightElbowAngle.worldDegrees?.isFinite() == true)
    val source: PoseFrame = frame(0, 0.24f, 0.41f, 0.96f, 800, 800, 1f)
    val zeroLength: PoseFrame = source.copy(landmarks = source.landmarks.map {
        if (it.index == 16) source.landmarks[14].copy(index = 16) else it
    })
    check(extractPoseFeatures(zeroLength).rightElbowAngle == JointAngles(null, null))
    verifyPolicySwitching()
    verifyTrends()
    verifyReadiness()
    verifyConfirmationAfterSuppression()
    println("PASS synthetic: geometry, all 3 selectors, 33/100/200ms sampling, wrong direction, repeat/reversal, confirmation after suppression, reach/hold/leave, occlusion and timestamp interruption")
}
