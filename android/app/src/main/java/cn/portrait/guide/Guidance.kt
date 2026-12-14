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

// 正面单人，单位为肩中点到髋中点的长度，横轴指向人物自己的右侧。
internal fun measure(points: List<Joint>, aspect: Float): Measurement {
    if (points.isEmpty()) return Measurement(null, "请面向镜头，露出双臂和腰部")
    if (listOf(11, 12, 23, 24).any { !points[it].visible }) return Measurement(null, "请露出双肩和腰部")
    if (!points[16].visible) return Measurement(null, "请露出右手腕")
    if (!points[14].visible) return Measurement(null, "请露出右肘")
    if (!points[15].visible) return Measurement(null, "请露出左手腕")

    fun dx(a: Int, b: Int): Float = (points[a].x - points[b].x) * aspect
    fun dy(a: Int, b: Int): Float = points[a].y - points[b].y
    val x: Float = (dx(11, 23) + dx(12, 24)) / 2
    val y: Float = (dy(11, 23) + dy(12, 24)) / 2
    val length2: Float = x * x + y * y
    if (length2 < 0.01f || y >= 0f) return Measurement(null, "请靠近镜头，正面站立")
    fun offset(i: Int, origin: Int): Offset2 = Offset2(
        (dx(i, origin) * y - dy(i, origin) * x) / length2,
        (dx(i, origin) * x + dy(i, origin) * y) / length2
    )
    if (offset(12, 11).out < 0.35f) return Measurement(null, "请正对镜头")
    return Measurement(Features(offset(16, 24), offset(14, 12), offset(15, 23)), "")
}

internal const val READY_MESSAGE: String = "手臂已到位，可以拍摄"

internal data class Step(val done: Int, val message: String, val hold: Int)

internal class Guidance(private val target: Features) {
    private var anchor: Features? = null
    private var since: Long = 0L
    private var previous: Long = -1L

    fun update(input: Measurement, ms: Long): Step {
        if (ms - previous !in 1L..500L) anchor = null
        previous = ms
        val p: Features? = input.pose
        val correction: Step? = when {
            p == null -> Step(0, input.problem, 0)
            p.wrist.distance(target.wrist) > 0.18f -> Step(0, "右手往腰边收", 0)
            p.elbow.out < target.elbow.out - 0.15f -> Step(1, "右肘向外打开一点", 0)
            p.elbow.out > target.elbow.out + 0.15f -> Step(1, "右肘向里收一点", 0)
            abs(p.elbow.up - target.elbow.up) > 0.2f ->
                Step(1, if (p.elbow.up < target.elbow.up) "右肘抬高一点" else "右肘放低一点", 0)
            p.left.distance(target.left) > 0.23f || p.left.up >= 0f -> Step(2, "左手自然垂在身侧", 0)
            else -> null
        }
        if (correction != null) {
            anchor = null
            return correction
        }
        val start: Features? = anchor
        if (start == null || start.change(checkNotNull(p)) > 0.09f) {
            anchor = p
            since = ms
        }
        val percent: Int = ((ms - since).coerceIn(0L, 800L) / 8).toInt()
        return Step(3, if (percent == 100) READY_MESSAGE else "保持当前动作", percent)
    }
}
