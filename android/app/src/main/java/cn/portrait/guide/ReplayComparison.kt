package cn.portrait.guide

import java.util.Locale

internal data class PolicyFrame(val policy: GuidePolicy, val output: GuideOutput)
internal data class CommandDifference(val timeMs: Long, val frames: List<PolicyFrame>)

internal data class ReplayComparison(
    val header: RecordHeader,
    val results: Map<GuidePolicy, ReplayStats>,
    val inferenceSamples: Int,
    val medianMs: Long?,
    val p95Ms: Long?,
    val differingCommandFrames: Int,
    val firstDifference: CommandDifference?
) {
    fun describe(): String = buildString {
        appendLine("记录 ${header.id}")
        appendLine("原策略 ${header.policy.label} · ${header.parameters}")
        appendLine("模型 ${header.model} · 复算参数 ${GuideParameters.VERSION}")
        if (header.parameters != GuideParameters.VERSION) appendLine("记录参数与本次复算参数不同")
        if (header.target == null) appendLine("这份记录未设置参考动作，三种策略均没有指导目标。")
        val input: ReplayStats = results.getValue(GuidePolicy.FIXED)
        appendLine("${seconds(input.durationMs)} · ${input.frames} 帧 · 三项可观测 ${input.valid} 帧")
        val rate: String = String.format(Locale.ROOT, "%.1f%%", 100.0 * input.valid / input.frames)
        appendLine("三项可观测占比 $rate")
        input.fps?.let { appendLine(String.format(Locale.ROOT, "平均分析帧率 %.1f FPS", it)) }
        if (inferenceSamples > 0) {
            appendLine("推理耗时（${inferenceSamples} 帧）P50 $medianMs ms · P95 $p95Ms ms")
        }
        appendLine()
        for ((policy: GuidePolicy, stats: ReplayStats) in results) {
            appendLine(policy.label)
            appendLine("发布 ${stats.commands} · 重复 ${stats.repeats} · 反向 ${stats.reversals} · 进入可拍 ${stats.readyEntries}")
            appendLine("退出可拍 ${stats.readyTransitions - stats.readyEntries}")
            stats.firstReadyMs?.let { appendLine("首次可拍 ${seconds(it)}") }
        }
        appendLine()
        appendLine("指令发布不同的帧 $differingCommandFrames")
        firstDifference?.let { difference ->
            appendLine("首次差异 ${seconds(difference.timeMs)}")
            for ((policy: GuidePolicy, output: GuideOutput) in difference.frames) {
                val selected: String = output.selected?.action?.label ?: "—"
                val trend: String = output.trend?.label ?: "—"
                appendLine("${policy.label.substringBefore(' ')} · ${output.command?.text ?: "未发布"}")
                appendLine("${output.state.label} · 选择 $selected · $trend")
            }
        }
        append("数值来自同一份记录的离线复算。发布是算法事件，误报、漏报和实际摆姿用时需要另行测量。")
    }
}

private fun seconds(ms: Long): String = String.format(Locale.ROOT, "%.3f 秒", ms / 1000.0)

/** All selectors consume the same features and relative timestamp before advancing the reader. */
internal fun compareRecording(reader: PoseRecordReader, shouldStop: () -> Boolean): ReplayComparison? {
    val guides: Map<GuidePolicy, MotionGuidance> = GuidePolicy.entries.associateWith { MotionGuidance(reader.header.target, it) }
    val metrics: Map<GuidePolicy, ReplayMetrics> = GuidePolicy.entries.associateWith { ReplayMetrics() }
    var results: Map<GuidePolicy, ReplayStats> = emptyMap()
    var first: CommandDifference? = null
    var differing: Int = 0
    val costs: MutableList<Long> = mutableListOf()
    while (!shouldStop()) {
        val frame: RecordedFrame = reader.next() ?: run {
            costs.sort()
            return ReplayComparison(reader.header, results, costs.size, percentile(costs, 50),
                percentile(costs, 95), differing, first)
        }
        frame.inferenceMs?.let { costs.add(it) }
        val features: PoseFeatures = extractPoseFeatures(frame.pose)
        val policies: List<PolicyFrame> = guides.map { (policy, guide) -> PolicyFrame(policy, guide.update(frame.pose, features)) }
        results = policies.associate { (policy, output) -> policy to metrics.getValue(policy).add(frame, features, output) }
        if (policies.any { it.output.command != policies.first().output.command }) {
            differing++
            if (first == null) first = CommandDifference(frame.pose.timeMs, policies)
        }
    }
    return null
}
