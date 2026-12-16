package cn.portrait.guide

import kotlin.math.abs

internal enum class GuidePolicy(val label: String) {
    FIXED("A · 固定顺序"),
    LARGEST("B · 最大归一化偏差"),
    DYNAMIC("C · 依赖与运动趋势")
}

internal enum class PoseAction(val label: String, val prerequisite: PoseAction?) {
    WRIST("右手", null), ELBOW("右肘", WRIST), LEFT("左手", null)
}

internal enum class MotionTrend(val label: String) {
    UNKNOWN("有效样本不足"), UNRELIABLE("观测不可靠"), APPROACHING("正在接近"),
    AWAY("正在远离"), STILL("基本静止"), WAVERING("来回抖动"), REACHED("已到位")
}

internal enum class GuideState(val label: String) {
    NO_TARGET("等待参考图"), NO_PERSON("等待人物入镜"), UNRELIABLE("等待可靠观测"),
    SELECTING("选择待调整动作"), ISSUED("发布指导"), EXECUTING("等待执行"), CHECKING("检查动作进展"),
    LOCAL_REACHED("局部到位"), HOLDING("整体稳定判断"), READY("可以拍摄"), INTERRUPTED("观测中断")
}

internal object GuideParameters {
    const val VERSION: String = "arm-20261216-v3"
    // Sample at most once per 50 ms. Compare medians in two halves of the time window.
    const val WINDOW_MS: Long = 700L
    const val SAMPLE_INTERVAL_MS: Long = 50L
    const val MIN_TREND_SPAN_MS: Long = 400L
    const val MIN_SEGMENT_SAMPLES: Int = 2
    // Error and hysteresis are in multiples of each action's tolerance.
    const val CHANGE: Float = 0.12f
    const val WAVERING_SPAN: Float = 0.24f
    const val RETAIN_BONUS: Float = 0.25f
    const val MIN_HOLD_FRAMES: Int = 4
    const val CONFIRM_MS: Long = 350L
    const val REVERSE_CONFIRM_MS: Long = 650L
    const val SPEECH_INTERVAL_MS: Long = 2200L
    const val REPEAT_MS: Long = 3300L
}

internal enum class Movement(val words: String) {
    PERSON_RIGHT("向你右侧移一点"), PERSON_LEFT("向你左侧移一点"),
    RAISE("抬高一点"), LOWER("放低一点");

    val opposite: Movement get() = when (this) {
        PERSON_RIGHT -> PERSON_LEFT
        PERSON_LEFT -> PERSON_RIGHT
        RAISE -> LOWER
        LOWER -> RAISE
    }
}

internal data class ActionDifference(
    val action: PoseAction,
    val current: Offset2?,
    val target: Offset2,
    val direction: Movement?,
    val normalizedError: Float?,
    val reliability: Float?,
    val satisfied: Boolean?,
    val instruction: String?
) {
    val prerequisite: PoseAction? get() = action.prerequisite
}

internal data class GuideCommand(val action: PoseAction, val direction: Movement?, val text: String)
internal data class GuideOutput(
    val state: GuideState,
    val message: String,
    val holdPercent: Int,
    val differences: List<ActionDifference>,
    val selected: ActionDifference?,
    val trend: MotionTrend?,
    val command: GuideCommand?
)

internal fun comparePose(features: PoseFeatures, target: Features): List<ActionDifference> = listOf(
    difference(PoseAction.WRIST, features.rightWrist, target.wrist),
    difference(PoseAction.ELBOW, features.rightElbow, target.elbow),
    difference(PoseAction.LEFT, features.leftWrist, target.left)
)

private fun difference(action: PoseAction, sample: Reliable<Offset2>?, goal: Offset2): ActionDifference {
    if (sample == null) return ActionDifference(action, null, goal, null, null, null, null, null)
    val current: Offset2 = sample.value
    val dx: Float = goal.out - current.out
    val dy: Float = goal.up - current.up
    val (normalized: Float, lateral: Boolean) = when (action) {
        PoseAction.WRIST -> current.distance(goal) / ArmRules.WRIST_TOLERANCE to (abs(dx) >= abs(dy))
        PoseAction.ELBOW -> {
            val horizontal: Float = abs(dx) / ArmRules.ELBOW_OUT_TOLERANCE
            val vertical: Float = abs(dy) / ArmRules.ELBOW_UP_TOLERANCE
            maxOf(horizontal, vertical) to (horizontal >= vertical)
        }
        PoseAction.LEFT -> {
            val aboveHip: Boolean = current.up >= 0f
            val radial: Float = current.distance(goal) / ArmRules.LEFT_TOLERANCE
            maxOf(radial, if (aboveHip) 1.01f + current.up / ArmRules.LEFT_TOLERANCE else 0f) to
                (!aboveHip && abs(dx) >= abs(dy))
        }
    }
    val satisfied: Boolean = when (action) {
        PoseAction.ELBOW -> elbowCorrection(current, goal) == null
        else -> normalized <= 1f
    }
    val direction: Movement? = when {
        satisfied -> null
        lateral && dx > 0f -> Movement.PERSON_RIGHT
        lateral -> Movement.PERSON_LEFT
        dy > 0f -> Movement.RAISE
        else -> Movement.LOWER
    }
    val instruction: String? = direction?.let {
        if (action == PoseAction.ELBOW && lateral) {
            if (it == Movement.PERSON_RIGHT) "右肘向外打开一点" else "右肘向里收一点"
        } else action.label + it.words
    }
    return ActionDifference(action, current, goal, direction, normalized, sample.reliability, satisfied, instruction)
}

private data class ErrorSample(val timeMs: Long, val error: Float)

private class MotionWindow {
    private val samples: ArrayDeque<ErrorSample> = ArrayDeque()

    fun observe(difference: ActionDifference, now: Long): MotionTrend {
        val error: Float = difference.normalizedError ?: run {
            samples.clear()
            return MotionTrend.UNRELIABLE
        }
        while (samples.isNotEmpty() && now - samples.first().timeMs > GuideParameters.WINDOW_MS) samples.removeFirst()
        if (samples.isEmpty() || now - samples.last().timeMs >= GuideParameters.SAMPLE_INTERVAL_MS) {
            samples.addLast(ErrorSample(now, error))
        }
        if (difference.satisfied == true) return MotionTrend.REACHED
        if (now - samples.first().timeMs < GuideParameters.MIN_TREND_SPAN_MS) return MotionTrend.UNKNOWN
        val middle: Long = (now + samples.first().timeMs) / 2
        val (early: List<ErrorSample>, late: List<ErrorSample>) = samples.partition { it.timeMs <= middle }
        if (early.size < GuideParameters.MIN_SEGMENT_SAMPLES || late.size < GuideParameters.MIN_SEGMENT_SAMPLES) {
            return MotionTrend.UNKNOWN
        }
        val change: Float = median(late) - median(early)
        val span: Float = samples.maxOf { it.error } - samples.minOf { it.error }
        val changes: List<Float> = samples.zipWithNext { a, b -> b.error - a.error }
        val rising: Float = changes.sumOf { maxOf(0f, it).toDouble() }.toFloat()
        val falling: Float = changes.sumOf { maxOf(0f, -it).toDouble() }.toFloat()
        return when {
            span >= GuideParameters.WAVERING_SPAN && minOf(rising, falling) >= GuideParameters.WAVERING_SPAN ->
                MotionTrend.WAVERING
            change <= -GuideParameters.CHANGE -> MotionTrend.APPROACHING
            change >= GuideParameters.CHANGE -> MotionTrend.AWAY
            else -> MotionTrend.STILL
        }
    }

    fun reset(): Unit = samples.clear()

    private fun median(samples: List<ErrorSample>): Float {
        val errors: List<Float> = samples.map { it.error }.sorted()
        return (errors[(errors.size - 1) / 2] + errors[errors.size / 2]) / 2f
    }
}

/** Selection changes command events only. All policies share the prototype's stability measurements. */
internal class MotionGuidance(private val goal: Features?, private val policy: GuidePolicy) {
    private var baseline: Guidance? = goal?.let(::Guidance)
    private val windows: Map<PoseAction, MotionWindow> = PoseAction.entries.associateWith { MotionWindow() }
    private var previous: Long? = null
    private var active: PoseAction? = null
    private var proposal: GuideCommand? = null
    private var proposedAt: Long = 0L
    private var lastIssued: Long? = null
    private val issuedDirections: MutableMap<PoseAction, Movement> = mutableMapOf()
    private var issued: GuideCommand? = null

    fun update(frame: PoseFrame, features: PoseFeatures): GuideOutput {
        val target: Features = goal ?: return status(GuideState.NO_TARGET, "点击左上角选择右手扶腰参考图", emptyList())
        val candidates: List<ActionDifference> = comparePose(features, target)
        val now: Long = frame.timeMs
        val lastFrame: Long? = previous
        previous = now
        if (frame.status == PoseStatus.INVALID || (lastFrame != null && now - lastFrame !in 1L..ArmRules.MAX_GAP_MS)) {
            resetObservation()
            return status(GuideState.INTERRUPTED, "姿态观测中断，正在重新检查", candidates)
        }
        if (features.problem != PoseProblem.NONE) {
            resetObservation()
            val state: GuideState = if (features.problem == PoseProblem.NO_PERSON) GuideState.NO_PERSON else GuideState.UNRELIABLE
            return status(state, features.problem.message, candidates)
        }

        val tracker: Guidance = checkNotNull(baseline)
        val legacy: Step = tracker.update(features.armMeasurement(), now)
        val trends: Map<PoseAction, MotionTrend> = candidates.associate { it.action to windows.getValue(it.action).observe(it, now) }
        if (legacy.done == 3) {
            clearSelection()
            val percent: Int = if (tracker.holdFrames >= GuideParameters.MIN_HOLD_FRAMES) legacy.hold else minOf(99, legacy.hold)
            val ready: Boolean = percent == 100
            return GuideOutput(
                if (ready) GuideState.READY else GuideState.HOLDING, if (ready) READY_MESSAGE else "保持当前动作",
                percent, candidates, null, MotionTrend.REACHED, null
            )
        }

        val pending: List<ActionDifference> = candidates.filter { it.satisfied == false }
        val chosen: ActionDifference? = when (policy) {
            GuidePolicy.FIXED -> if (candidates.any { it.satisfied == null }) null else candidates[legacy.done]
            GuidePolicy.LARGEST -> pending.maxByOrNull { checkNotNull(it.normalizedError) }
            GuidePolicy.DYNAMIC -> chooseDynamic(pending, candidates, trends)
        }
        if (chosen == null) {
            clearSelection()
            return status(GuideState.UNRELIABLE, features.armMeasurement().problem, candidates)
        }
        val oldAction: PoseAction? = active
        val reached: Boolean = oldAction != null && candidates[oldAction.ordinal].satisfied == true
        active = chosen.action
        val trend: MotionTrend = trends.getValue(chosen.action)
        val text: String = if (policy == GuidePolicy.FIXED) legacy.message else checkNotNull(chosen.instruction)
        val direction: Movement? = if (policy == GuidePolicy.FIXED) baselineDirection(text) else chosen.direction
        val command: GuideCommand = GuideCommand(chosen.action, direction, text)
        if (policy == GuidePolicy.DYNAMIC && (trend == MotionTrend.APPROACHING || trend == MotionTrend.WAVERING)) {
            // Time spent observing an ongoing adjustment is not evidence to issue a command.
            proposal = null
            return GuideOutput(GuideState.CHECKING,
                if (trend == MotionTrend.APPROACHING) "动作正在接近目标" else "放慢动作，保持平稳",
                0, candidates, chosen, trend, null)
        }
        if (proposal != command) {
            proposal = command
            proposedAt = now
        }
        val oldDirection: Movement? = issuedDirections[chosen.action]
        val reversal: Boolean = oldDirection != null && oldDirection.opposite == direction
        val waitMs: Long = if (reversal) GuideParameters.REVERSE_CONFIRM_MS else GuideParameters.CONFIRM_MS
        val sinceIssued: Long = lastIssued?.let { now - it } ?: Long.MAX_VALUE
        val mayRepeat: Boolean = policy == GuidePolicy.DYNAMIC && sinceIssued >= GuideParameters.REPEAT_MS &&
            (trend == MotionTrend.STILL || trend == MotionTrend.AWAY)
        val alreadyIssued: Boolean = issued == command
        val publish: Boolean = now - proposedAt >= waitMs && sinceIssued >= GuideParameters.SPEECH_INTERVAL_MS &&
            (!alreadyIssued || mayRepeat)
        val state: GuideState = when {
            publish -> GuideState.ISSUED
            reached -> GuideState.LOCAL_REACHED
            alreadyIssued -> GuideState.EXECUTING
            else -> GuideState.SELECTING
        }
        if (publish) {
            issued = command
            lastIssued = now
            direction?.let { issuedDirections[chosen.action] = it }
        }
        val message: String = if (reversal && !publish && !alreadyIssued) "正在确认调整方向" else text
        return GuideOutput(state, message, 0, candidates, chosen, trend, command.takeIf { publish })
    }

    private fun chooseDynamic(
        pending: List<ActionDifference>, candidates: List<ActionDifference>, trends: Map<PoseAction, MotionTrend>
    ): ActionDifference? {
        val eligible: List<ActionDifference> = pending.filter { delta ->
            val prerequisite: PoseAction? = delta.prerequisite
            prerequisite == null || candidates[prerequisite.ordinal].satisfied == true
        }
        val inProgress: ActionDifference? = eligible.find {
            it.action == active && trends[it.action] == MotionTrend.APPROACHING
        }
        if (inProgress != null) return inProgress
        return eligible.maxByOrNull {
            val weight: Float = if (trends[it.action] == MotionTrend.APPROACHING) 0.65f else 1f
            val retention: Float = if (it.action == active) GuideParameters.RETAIN_BONUS else 0f
            checkNotNull(it.normalizedError) * checkNotNull(it.reliability) * weight + retention
        }
    }

    private fun baselineDirection(text: String): Movement? = when (text) {
        "右肘向外打开一点" -> Movement.PERSON_RIGHT
        "右肘向里收一点" -> Movement.PERSON_LEFT
        "右肘抬高一点" -> Movement.RAISE
        "右肘放低一点" -> Movement.LOWER
        else -> null
    }

    private fun resetObservation() {
        baseline = goal?.let(::Guidance)
        windows.values.forEach(MotionWindow::reset)
        clearSelection()
    }

    private fun clearSelection() {
        active = null
        proposal = null
        issued = null
    }

    private fun status(state: GuideState, text: String, differences: List<ActionDifference>): GuideOutput =
        GuideOutput(state, text, 0, differences, null,
            if (state == GuideState.UNRELIABLE || state == GuideState.INTERRUPTED) MotionTrend.UNRELIABLE else null, null)
}
