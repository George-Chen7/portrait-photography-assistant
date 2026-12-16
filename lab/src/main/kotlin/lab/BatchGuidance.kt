package cn.portrait.guide

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

// Only records created by the JVM smoke run use this ID. Real inputs retain their original model.
internal const val POSE_MODEL_ID: String = "synthetic-lab"

private class PolicyRun(target: Features?, val policy: GuidePolicy) {
    private val guide: MotionGuidance = MotionGuidance(target, policy)
    private val metrics: ReplayMetrics = ReplayMetrics()
    private var latest: ReplayStats? = null
    private var ready: Boolean = false
    private var transitions: Int = 0

    fun accept(frame: RecordedFrame, features: PoseFeatures) {
        val output: GuideOutput = guide.update(frame.pose, features)
        val nowReady: Boolean = output.state == GuideState.READY
        if (ready != nowReady) transitions++
        ready = nowReady
        latest = metrics.add(frame, features, output)
    }

    fun report(header: RecordHeader, costs: List<Long>): JSONObject {
        val stats: ReplayStats = checkNotNull(latest)
        return JSONObject()
            .put("id", header.id.toString()).put("model", header.model)
            .put("original_policy", header.policy.name).put("original_parameters", header.parameters)
            .put("has_target", header.target != null).put("policy", policy.name)
            .put("parameters", GuideParameters.VERSION).put("frames", stats.frames)
            .put("duration_ms", stats.durationMs).put("commands", stats.commands)
            .put("repeats", stats.repeats).put("reversals", stats.reversals)
            .put("ready_entries", stats.readyEntries).put("ready_transitions", transitions)
            .put("first_ready_ms", stats.firstReadyMs ?: JSONObject.NULL)
            .put("unobservable_fraction", (stats.frames - stats.valid).toDouble() / stats.frames)
            .put("inference_samples", costs.size)
            .put("inference_mean_ms", stats.averageInferenceMs ?: JSONObject.NULL)
            .put("inference_p50_ms", percentile(costs, 50) ?: JSONObject.NULL)
            .put("inference_p95_ms", percentile(costs, 95) ?: JSONObject.NULL)
    }
}

/** Nearest rank of recorded inference costs, excluding frames without a measurement. */
private fun percentile(sorted: List<Long>, percent: Int): Long? =
    if (sorted.isEmpty()) null else sorted[(sorted.size * percent - 1) / 100]

private fun evaluate(reader: PoseRecordReader): List<JSONObject> {
    val runs: List<PolicyRun> = GuidePolicy.entries.map { PolicyRun(reader.header.target, it) }
    val costs: MutableList<Long> = mutableListOf()
    while (true) {
        val frame: RecordedFrame = reader.next() ?: break
        val features: PoseFeatures = extractPoseFeatures(frame.pose)
        frame.inferenceMs?.let { costs.add(it) }
        for (run: PolicyRun in runs) run.accept(frame, features)
    }
    costs.sort()
    return runs.map { it.report(reader.header, costs) }
}

internal fun batchReports(directory: File): List<JSONObject> {
    require(directory.isDirectory) { "记录目录不存在 $directory" }
    val store: PoseRecordStore = PoseRecordStore(directory)
    val inputs: List<File> = store.list().sortedBy { it.name }
    require(inputs.isNotEmpty()) { "目录内没有 UUID.jsonl 记录 $directory" }
    return inputs.flatMap { file ->
        try {
            PoseRecordReader(file, UUID.fromString(file.nameWithoutExtension)).use(::evaluate)
        } catch (error: InvalidPoseRecording) {
            throw InvalidPoseRecording("记录 ${file.name} 无效：${error.message}", error)
        }
    }
}

/** Run batchGuidance --args="<record directory> <new report.json>". A malformed session aborts the batch. */
fun main(args: Array<String>) {
    require(args.size == 2) { "需要记录目录及新报告路径（.json）" }
    val output: File = File(args[1])
    require(output.extension == "json") { "报告需使用 .json 后缀" }
    val reports: List<JSONObject> = batchReports(File(args[0]))
    Files.writeString(output.toPath(), JSONArray(reports).toString(2),
        StandardOpenOption.CREATE_NEW)
    println("Saved ${reports.size} policy results to $output")
}
