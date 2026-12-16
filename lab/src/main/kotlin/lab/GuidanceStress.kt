package cn.portrait.guide

import kotlin.random.Random

private fun observe(guide: MotionGuidance, ms: Long, wrist: Float, confidence: Float): GuideOutput {
    val sample: PoseFrame = frame(ms, wrist, 0.4f, confidence, 800, 800, 1f)
    return guide.update(sample, extractPoseFeatures(sample))
}

private fun verifyBoundaries(policy: GuidePolicy) {
    val guide: MotionGuidance = MotionGuidance(target, policy)
    for (ms: Long in listOf(0L, 100L, 600L, 799L, 800L)) {
        val result: GuideOutput = observe(guide, ms, 0.2f, MIN_RELIABILITY)
        check(result.state == if (ms == 800L) GuideState.READY else GuideState.HOLDING) { result }
    }
    check(observe(guide, 1301, 0.2f, 1f).state == GuideState.INTERRUPTED)
    check(observe(guide, 1400, 0.2f, 1f).holdPercent == 0)
    check(observe(guide, 1500, 0.2f, Math.nextDown(MIN_RELIABILITY)).state == GuideState.UNRELIABLE)
    for (ms: Long in 1600L..2400L step 100L) {
        check((observe(guide, ms, 0.2f, 1f).state == GuideState.READY) == (ms == 2400L))
    }
    check(observe(guide, 2500, 0.2f + ArmRules.WRIST_TOLERANCE - 0.0001f, 1f).state == GuideState.HOLDING)
    check(observe(guide, 2600, 0.2f + ArmRules.WRIST_TOLERANCE + 0.0001f, 1f).state != GuideState.HOLDING)
}

/** Deterministic jitter around a valid pose. The oracle uses the original timestamps, not the displayed percent. */
private fun verifyJitter(policy: GuidePolicy) {
    val random: Random = Random(1216)
    val guide: MotionGuidance = MotionGuidance(target, policy)
    var now: Long = 0L
    var since: Long = 0L
    var count: Int = 0
    var readyFrames: Int = 0
    var missing: Int = 0
    var gaps: Int = 0
    repeat(12000) { index ->
        val gap: Long = if (index % 89 == 88) 501L else random.nextLong(20L, 161L)
        now += gap
        val confidence: Float = if (index % 53 == 52) 0.64f else 0.9f
        val wrist: Float = 0.2f + (random.nextFloat() - 0.5f) * 0.06f
        val output: GuideOutput = observe(guide, now, wrist, confidence)
        if (gap > 500L || confidence < 0.65f) {
            if (gap > 500L) gaps++ else missing++
            count = 0
            check(output.holdPercent == 0)
        } else {
            if (count == 0) since = now
            count++
        }
        val expected: Boolean = count >= 4 && now - since >= 800L
        if (expected) readyFrames++
        check((output.state == GuideState.READY) == expected && output.command == null) {
            "policy=$policy index=$index count=$count duration=${now - since} output=$output"
        }
    }
    println("$policy frames=12000 gaps=$gaps unreliable=$missing ready=$readyFrames")
}

private fun compareMovement(policy: GuidePolicy) {
    val guide: MotionGuidance = MotionGuidance(target, policy)
    var published: Int = 0
    var checks: Int = 0
    repeat(100) { cycle ->
        for (step: Int in 0..49) {
            val ms: Long = (cycle * 50L + step) * 100L
            val wrist: Float = when {
                step < 20 -> -0.35f + step * 0.01f
                step < 35 -> if (step % 2 == 0) -0.24f else -0.32f
                else -> 0.2f
            }
            val output: GuideOutput = observe(guide, ms, wrist, 0.96f)
            check((output.state == GuideState.READY) == (step >= 43))
            if (output.command != null) published++
            if (output.state == GuideState.CHECKING) checks++
        }
    }
    println("$policy motionFrames=5000 commands=$published checking=$checks")
}

/** A zero displayed percentage need not mean the pose has just been acquired. */
private fun auditLimits(policy: GuidePolicy) {
    val guide: MotionGuidance = MotionGuidance(target, policy)
    val last: GuideOutput = listOf(0L, 1L, 401L, 800L).map { observe(guide, it, 0.2f, 1f) }.last()
    check(last.state == GuideState.READY && last.holdPercent == 100) { last }
    println("$policy fourFramesAt0_1_401_800=${last.state} hold=${last.holdPercent}")
    val sample: PoseFrame = frame(0, 0.2f, 0.4f, 1f, 800, 800, 1f)
    val base: PoseFeatures = extractPoseFeatures(sample)
    var conflicts: Int = 0
    for (index: Int in 11..80) {
        val goal: Features = target.copy(elbow = Offset2(index / 100f, -0.35f))
        for (sign: Int in listOf(-1, 1)) {
            val edge: Float = goal.elbow.out + sign * ArmRules.ELBOW_OUT_TOLERANCE
            val features: PoseFeatures = base.copy(rightElbow = Reliable(Offset2(edge, -0.35f), 1f))
            val result: GuideOutput = MotionGuidance(goal, policy).update(sample, features)
            if (result.state != GuideState.HOLDING || result.differences.any { it.satisfied != true }) conflicts++
            val beyond: Float = if (sign < 0) Math.nextDown(edge) else Math.nextUp(edge)
            val invalid: PoseFeatures = base.copy(rightElbow = Reliable(Offset2(beyond, -0.35f), 1f))
            val outside: GuideOutput = MotionGuidance(goal, policy).update(sample, invalid)
            check(outside.selected?.action == PoseAction.ELBOW && outside.selected.satisfied == false) { outside }
        }
    }
    check(conflicts == 0) { "$policy edge discrepancies=$conflicts" }
    println("$policy elbowToleranceEdges=140 holdingWithUnsatisfiedAction=$conflicts")
}

fun main() {
    for (policy: GuidePolicy in GuidePolicy.entries) {
        auditLimits(policy)
        verifyBoundaries(policy)
        verifyJitter(policy)
        compareMovement(policy)
    }
}
