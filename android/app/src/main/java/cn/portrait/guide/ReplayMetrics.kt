package cn.portrait.guide

import java.util.Locale

internal data class ReplayStats(
    val durationMs: Long, val frames: Int, val valid: Int, val commands: Int, val repeats: Int,
    val reversals: Int, val readyEntries: Int, val readyTransitions: Int, val firstReadyMs: Long?, val averageInferenceMs: Double?
) {
    val fps: Float? get() = if (durationMs > 0L) (frames - 1) * 1000f / durationMs else null

    fun describe(): String {
        val time: String = String.format(Locale.ROOT, "%.2f s", durationMs / 1000.0)
        val cost: String = averageInferenceMs?.let { String.format(Locale.ROOT, "%.1f ms", it) } ?: "—"
        return "$time · $frames 帧 · 三项可观测 $valid 帧\n发布 $commands · 重复 $repeats · 反向 $reversals · 可拍 $readyEntries\n平均推理 $cost"
    }
}

internal class ReplayMetrics {
    private var frames: Int = 0
    private var valid: Int = 0
    private var commands: Int = 0
    private var repeats: Int = 0
    private var reversals: Int = 0
    private var readyEntries: Int = 0
    private var firstReadyMs: Long? = null
    private var readyTransitions: Int = 0
    private var previouslyReady: Boolean = false
    private val lastByAction: MutableMap<PoseAction, GuideCommand> = mutableMapOf()
    private var inferenceCount: Int = 0
    private var inferenceSum: Double = 0.0

    fun add(frame: RecordedFrame, features: PoseFeatures, guide: GuideOutput): ReplayStats {
        frames++
        if (features.armMeasurement().pose != null) valid++
        val ready: Boolean = guide.state == GuideState.READY
        if (ready && !previouslyReady) {
            readyEntries++
            if (firstReadyMs == null) firstReadyMs = frame.pose.timeMs
        }
        if (ready != previouslyReady) readyTransitions++
        previouslyReady = ready
        guide.command?.let { command ->
            commands++
            val last: GuideCommand? = lastByAction.put(command.action, command)
            if (last == command) repeats++
            val direction: Movement? = last?.direction
            if (direction != null && direction.opposite == command.direction) reversals++
        }
        frame.inferenceMs?.let {
            inferenceCount++
            inferenceSum += it
        }
        return ReplayStats(frame.pose.timeMs, frames, valid, commands, repeats, reversals,
            readyEntries, readyTransitions, firstReadyMs, if (inferenceCount > 0) inferenceSum / inferenceCount else null)
    }
}

/** Nearest rank of recorded inference costs, excluding frames without a measurement. */
internal fun percentile(sorted: List<Long>, percent: Int): Long? =
    if (sorted.isEmpty()) null else sorted[(sorted.size * percent - 1) / 100]
