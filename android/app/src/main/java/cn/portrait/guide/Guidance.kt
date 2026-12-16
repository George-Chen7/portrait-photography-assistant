package cn.portrait.guide

import kotlin.math.abs
import kotlin.math.hypot

internal data class Joint(val x: Float, val y: Float, val visible: Boolean)
internal data class Offset2(val out: Float, val up: Float) {
    fun distance(other: Offset2): Float = hypot(out - other.out, up - other.up)
}

internal data class Features(val wrist: Offset2, val elbow: Offset2, val left: Offset2) {
    fun change(other: Features): Float = maxOf(
        wrist.distance(other.wrist), elbow.distance(other.elbow), left.distance(other.left)
    )
}

internal data class Measurement(val pose: Features?, val problem: String)

/** The prototype guides this frontal arm pose. The accepted photo supplies the exact offsets. */
internal fun armReferenceProblem(target: Features): String? = when {
    target.wrist.up !in -0.15f..0.6f || target.wrist.out !in -0.35f..0.55f -> "右手需要放在腰侧"
    target.elbow.out <= 0.1f -> "右肘需要向外打开"
    target.left.up >= 0f -> "左手需要垂在身侧"
    else -> null
}

internal val TORSO_POINTS: List<Int> = listOf(11, 12, 23, 24)

// Image distances are scaled by height before projection. Offsets use torso lengths.
internal class TorsoPlane(
    private val points: List<Joint>, private val aspect: Float,
    val x: Float, val y: Float, val length2: Float
) {
    fun offset(i: Int, origin: Int): Offset2 {
        val dx: Float = (points[i].x - points[origin].x) * aspect
        val dy: Float = points[i].y - points[origin].y
        return Offset2((dx * y - dy * x) / length2, (dx * x + dy * y) / length2)
    }
}

internal fun torsoPlane(points: List<Joint>, aspect: Float): TorsoPlane? {
    if (!aspect.isFinite() || aspect <= 0f || TORSO_POINTS.any { points.getOrNull(it)?.visible != true }) return null
    val x: Float = ((points[11].x - points[23].x) * aspect + (points[12].x - points[24].x) * aspect) / 2
    val y: Float = ((points[11].y - points[23].y) + (points[12].y - points[24].y)) / 2
    val length2: Float = x * x + y * y
    if (!length2.isFinite() || length2 < 0.01f || y >= 0f) return null
    return TorsoPlane(points, aspect, x, y, length2)
}

internal fun measure(points: List<Joint>, aspect: Float): Measurement {
    if (points.isEmpty()) return Measurement(null, "请面向镜头，露出双臂和腰部")
    if (TORSO_POINTS.any { points.getOrNull(it)?.visible != true }) return Measurement(null, "请露出双肩和腰部")
    if (!points[16].visible) return Measurement(null, "请露出右手腕")
    if (!points[14].visible) return Measurement(null, "请露出右肘")
    if (!points[15].visible) return Measurement(null, "请露出左手腕")

    val torso: TorsoPlane = torsoPlane(points, aspect) ?: return Measurement(null, "请靠近镜头，正面站立")
    if (torso.offset(12, 11).out < 0.35f) return Measurement(null, "请正对镜头")
    return Measurement(Features(torso.offset(16, 24), torso.offset(14, 12), torso.offset(15, 23)), "")
}

internal const val READY_MESSAGE: String = "手臂已到位，可以拍摄"

internal object ArmRules {
    // Torso lengths and milliseconds. Initial values from the working prototype.
    const val WRIST_TOLERANCE: Float = 0.18f
    const val ELBOW_OUT_TOLERANCE: Float = 0.15f
    const val ELBOW_UP_TOLERANCE: Float = 0.20f
    const val LEFT_TOLERANCE: Float = 0.23f
    const val HOLD_DRIFT: Float = 0.09f
    const val HOLD_MS: Long = 800L
    const val MAX_GAP_MS: Long = 500L
}

internal fun elbowCorrection(current: Offset2, goal: Offset2): String? = when {
    current.out < goal.out - ArmRules.ELBOW_OUT_TOLERANCE -> "右肘向外打开一点"
    current.out > goal.out + ArmRules.ELBOW_OUT_TOLERANCE -> "右肘向里收一点"
    abs(current.up - goal.up) > ArmRules.ELBOW_UP_TOLERANCE ->
        if (current.up < goal.up) "右肘抬高一点" else "右肘放低一点"
    else -> null
}

internal data class Step(val done: Int, val message: String, val hold: Int)

internal class Guidance(private val target: Features) {
    var holdFrames: Int = 0
        private set

    private var anchor: Features? = null
    private var since: Long = 0L
    private var previous: Long = -1L

    fun update(input: Measurement, ms: Long): Step {
        if (ms - previous !in 1L..ArmRules.MAX_GAP_MS) anchor = null
        previous = ms
        val p: Features? = input.pose
        val elbowMessage: String? = p?.let { elbowCorrection(it.elbow, target.elbow) }
        val correction: Step? = when {
            p == null -> Step(0, input.problem, 0)
            p.wrist.distance(target.wrist) > ArmRules.WRIST_TOLERANCE -> Step(0, "右手往腰边收", 0)
            elbowMessage != null -> Step(1, elbowMessage, 0)
            p.left.distance(target.left) > ArmRules.LEFT_TOLERANCE || p.left.up >= 0f -> Step(2, "左手自然垂在身侧", 0)
            else -> null
        }
        if (correction != null) {
            anchor = null
            holdFrames = 0
            return correction
        }
        val start: Features? = anchor
        if (start == null || start.change(checkNotNull(p)) > ArmRules.HOLD_DRIFT) {
            anchor = p
            since = ms
            holdFrames = 0
        }
        holdFrames++
        val percent: Int = ((ms - since).coerceIn(0L, ArmRules.HOLD_MS) * 100 / ArmRules.HOLD_MS).toInt()
        return Step(3, if (percent == 100) READY_MESSAGE else "保持当前动作", percent)
    }
}
