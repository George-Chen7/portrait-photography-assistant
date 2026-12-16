package cn.portrait.guide

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

private const val SAMPLES: Int = 41
private const val PERIOD_MS: Long = 100L

private data class OcclusionSample(val pose: PoseFrame, val features: PoseFeatures)

private fun samples(confidence: Float): List<OcclusionSample> = List(SAMPLES) { index ->
    val pose: PoseFrame = frame(index * PERIOD_MS, target.wrist.out, target.elbow.out, confidence, 800, 800, 1f)
    OcclusionSample(pose, extractPoseFeatures(pose))
}

private class Totals {
    var trials: Int = 0
    var ready: Int = 0
    var entries: Int = 0
    var exits: Int = 0
    var firstSumMs: Long = 0L
}

/** Visit every placement once. Group by the number of contiguous low-confidence runs. */
private class OcclusionStudy(private val missing: Int) {
    private val reliable: List<OcclusionSample> = samples(0.96f)
    private val unreliable: List<OcclusionSample> = samples(0.64f)
    private val groups: List<Totals> = List(missing + 1) { Totals() }
    private val low: BooleanArray = BooleanArray(SAMPLES)

    fun rows(): List<String> {
        place(0, missing, 0)
        return (1..missing).map { runs ->
            val t: Totals = groups[runs]
            "$missing,$runs,${t.trials},${t.ready},${t.entries},${t.exits},${t.firstSumMs}"
        }
    }

    private fun place(start: Int, remaining: Int, runs: Int) {
        if (remaining == 0) {
            evaluate(groups[runs])
            return
        }
        for (index: Int in start..SAMPLES - remaining) {
            low[index] = true
            place(index + 1, remaining - 1, if (index > 0 && low[index - 1]) runs else runs + 1)
            low[index] = false
        }
    }

    private fun evaluate(totals: Totals) {
        val guides: List<MotionGuidance> = GuidePolicy.entries.map { MotionGuidance(target, it) }
        totals.trials++
        var consecutive: Int = 0
        var ever: Boolean = false
        for (index: Int in low.indices) {
            val sample: OcclusionSample = if (low[index]) unreliable[index] else reliable[index]
            if (low[index] && consecutive >= 9) totals.exits++
            consecutive = if (low[index]) 0 else consecutive + 1
            // At 100 ms spacing, nine consecutive observations span exactly 800 ms.
            for (guide: MotionGuidance in guides) {
                val output: GuideOutput = guide.update(sample.pose, sample.features)
                check((output.state == GuideState.READY) == (consecutive >= 9) && output.command == null) {
                    "index=$index mask=${low.contentToString()} output=$output"
                }
            }
            if (consecutive == 9) {
                totals.entries++
                if (!ever) {
                    totals.ready++
                    totals.firstSumMs += sample.pose.timeMs
                    ever = true
                }
            }
        }
    }
}

fun main(args: Array<String>) {
    require(args.size == 2 && args[1].endsWith(".csv")) { "请指定低可靠帧数和新的 .csv 文件" }
    val missing: Int = args[0].toInt()
    require(missing in 4..6) { "本实验枚举 4、5 或 6 个低可靠帧的位置" }
    val rows: List<String> = listOf("low_frames,runs,trials,ever_ready,entries,exits,first_ready_sum_ms") +
        OcclusionStudy(missing).rows()
    Files.write(Path.of(args[1]), rows, StandardOpenOption.CREATE_NEW)
    rows.forEach(::println)
}
