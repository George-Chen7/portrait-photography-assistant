package cn.portrait.guide

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.random.Random

private const val TRIALS: Int = 100
private const val WINDOW_MS: Long = 4000L

/** Independent per-frame observation errors around a stationary, correct wrist. */
private data class Condition(val stepMs: Long, val jitter: Float, val unreliable: Float) {
    fun runTrial(seed: Int): ReplayStats {
        val random: Random = Random(seed)
        val guides: List<MotionGuidance> = GuidePolicy.entries.map { MotionGuidance(target, it) }
        val metrics: ReplayMetrics = ReplayMetrics()
        var last: ReplayStats? = null
        for (ms: Long in 0L..WINDOW_MS step stepMs) {
            val wrist: Float = target.wrist.out + (2f * random.nextFloat() - 1f) * jitter
            val confidence: Float = if (random.nextFloat() < unreliable) 0.64f else 0.96f
            val pose: PoseFrame = frame(ms, wrist, target.elbow.out, confidence, 800, 800, 1f)
            val features: PoseFeatures = extractPoseFeatures(pose)
            val outputs: List<GuideOutput> = guides.map { it.update(pose, features) }
            check(outputs.all { it.command == null && it.state == outputs.first().state }) {
                "策略在稳定目标上产生不同状态或纠正指令 condition=$this seed=$seed ms=$ms"
            }
            last = metrics.add(RecordedFrame(pose, null), features, outputs.first())
        }
        return checkNotNull(last)
    }

    fun summary(): String {
        val trials: List<ReplayStats> = List(TRIALS) { runTrial(121600 + it) }
        val times: List<Long> = trials.mapNotNull { it.firstReadyMs }.sorted()
        val p50: String = percentile(times, 50)?.toString() ?: ""
        val p95: String = percentile(times, 95)?.toString() ?: ""
        val entries: Int = trials.sumOf { it.readyEntries }
        val exits: Int = trials.sumOf { it.readyTransitions } - entries
        return "$stepMs,$jitter,$unreliable,$TRIALS,${times.size},$p50,$p95,$entries,$exits"
    }
}

/** Each summary counts a shared sequence once, even though all policies consume it. */
fun main(args: Array<String>) {
    require(args.size == 1 && args[0].endsWith(".csv")) { "请指定新的 .csv 结果文件" }
    val rows: List<String> = buildList {
        add("interval_ms,jitter,low_probability,trials,ever_ready,first_ready_p50_ms,first_ready_p95_ms,entries,exits")
        for (step: Long in listOf(50L, 100L, 200L, 400L, 500L)) {
            for (jitter: Float in listOf(0f, 0.03f, 0.06f, 0.12f)) {
                for (low: Float in listOf(0f, 0.05f, 0.15f)) {
                    add(Condition(step, jitter, low).summary())
                }
            }
        }
    }
    Files.write(Path.of(args[0]), rows, StandardOpenOption.CREATE_NEW)
    println("Saved ${rows.size - 1} conditions x $TRIALS trials to ${args[0]}")
}
