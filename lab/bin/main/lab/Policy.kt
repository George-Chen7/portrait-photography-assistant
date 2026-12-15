package cn.portrait.guide

import kotlin.math.abs

internal val arms: List<Int> = listOf(13, 14, 15, 16)
internal typealias Pose = Map<Int, Offset2>
internal data class Frame(val ms: Long, val aspect: Float, val points: List<Joint>, val label: String)
internal data class Decision(val state: String, val message: String)
internal data class Delta(val id: Int, val x: Float, val y: Float, val error: Float)

internal fun coordinates(frame: Frame): Pose? {
    val p: List<Joint> = frame.points
    if (measure(p, frame.aspect).pose == null || !p[13].visible) return null
    val hx: Float = (p[23].x + p[24].x) / 2
    val hy: Float = (p[23].y + p[24].y) / 2
    val x: Float = ((p[11].x + p[12].x) / 2 - hx) * frame.aspect
    val y: Float = (p[11].y + p[12].y) / 2 - hy
    val d: Float = x * x + y * y
    return arms.associateWith { i ->
        val a: Float = (p[i].x - hx) * frame.aspect
        val b: Float = p[i].y - hy
        Offset2((a * y - b * x) / d, (a * x + b * y) / d)
    }
}

internal fun differences(p: Pose, target: Pose): List<Delta> = arms.map { i ->
    val a: Offset2 = p.getValue(i)
    val b: Offset2 = target.getValue(i)
    Delta(i, b.out - a.out, b.up - a.up, a.distance(b))
}

private fun instruction(d: Delta): Decision {
    val part: String = listOf("左肘", "右肘", "左手腕", "右手腕")[d.id - 13]
    val direction: String = if (abs(d.x) >= abs(d.y)) {
        if (d.x > 0) "向本人右侧移" else "向本人左侧移"
    } else if (d.y > 0) "抬高" else "放低"
    return Decision("adjust", part + direction)
}

internal interface Selector {
    fun select(options: List<Delta>, ms: Long): Decision
}

internal class Largest : Selector {
    override fun select(options: List<Delta>, ms: Long): Decision = instruction(options.maxBy { it.error })
}

// When the same arm has two errors, resolve the proximal joint first.
internal fun proximal(options: List<Delta>): List<Delta> = options.filter { d ->
    d.id < 15 || options.none { it.id == d.id - 2 }
}

internal data class Sample(val ms: Long, val error: Float)

private fun median(samples: List<Sample>): Float {
    val values: List<Float> = samples.map { it.error }.sorted()
    return (values[(values.size - 1) / 2] + values[values.size / 2]) / 2
}

internal fun approaching(samples: List<Sample>): Boolean {
    val now: Long = samples.last().ms
    val (early: List<Sample>, late: List<Sample>) = samples.partition { now - it.ms >= 200 }
    return early.size >= 2 && late.size >= 2 && median(early) - median(late) >= 0.04f
}

internal class Ordered(
    private val candidates: (List<Delta>) -> List<Delta>,
    private val waitForMotion: (List<Sample>) -> Boolean
) : Selector {
    private var active: Int? = null
    private val window: ArrayDeque<Sample> = ArrayDeque()

    override fun select(options: List<Delta>, ms: Long): Decision {
        val eligible: List<Delta> = candidates(options)
        val best: Delta = eligible.maxBy { it.error }
        val kept: Delta? = eligible.find { it.id == active }
        val chosen: Delta = if (kept != null && kept.error + 0.08f >= best.error) kept else best
        if (active != chosen.id) {
            active = chosen.id
            window.clear()
        }
        while (window.isNotEmpty() && ms - window.first().ms >= 400) window.removeFirst()
        window.addLast(Sample(ms, chosen.error))
        return if (waitForMotion(window)) Decision("observe", "观察移动趋势") else instruction(chosen)
    }
}

internal class Trial(private val selector: () -> Selector) {
    private var policy: Selector = selector()
    private var previous: Long = -1
    private var anchor: Pose? = null
    private var since: Long = 0

    fun update(ms: Long, pose: Pose?, errors: List<Delta>): Decision {
        if (pose == null || ms - previous > 500) {
            anchor = null
            policy = selector()
        }
        previous = ms
        if (pose == null) return Decision("invalid", "请正对镜头并露出双臂和腰部")
        val pending: List<Delta> = errors.filter { it.error > 0.18f }
        if (pending.isNotEmpty()) {
            anchor = null
            return policy.select(pending, ms)
        }
        policy = selector()
        val old: Pose? = anchor
        if (old == null || differences(pose, old).any { it.error > 0.09f }) {
            anchor = pose
            since = ms
        }
        return if (ms - since >= 800) Decision("ready", READY_MESSAGE) else Decision("hold", "保持当前动作")
    }
}
