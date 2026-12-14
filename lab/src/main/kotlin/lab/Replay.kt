package cn.portrait.guide

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.math.ceil

private val ids: List<Int> = listOf(11, 12, 13, 14, 15, 16, 23, 24)
private val header: String = "ms,aspect,label," + ids.flatMap { listOf("x$it", "y$it", "v$it") }.joinToString(",")

private fun parse(line: String, n: Int): Frame {
    val c: List<String> = line.split(',')
    require(c.size == 27) { "行 $n 需要27列" }
    val ms: Long = requireNotNull(c[0].toLongOrNull()) { "行 $n 时间戳错误" }
    val aspect: Float = requireNotNull(c[1].toFloatOrNull()) { "行 $n 宽高比错误" }
    require(ms >= 0 && aspect in 0.01f..100f && c[2] in listOf("?", "0", "1")) { "行 $n 时间、比例或标签越界" }
    val points: MutableList<Joint> = MutableList(33) { Joint(0f, 0f, false) }
    ids.forEachIndexed { i, id ->
        val k: Int = 3 + i * 3
        val x: Float? = c[k].toFloatOrNull()
        val y: Float? = c[k + 1].toFloatOrNull()
        require(x != null && y != null && x in 0f..1f && y in 0f..1f && c[k + 2] in listOf("0","1")) {
            "行 $n 关节 $id 需要归一化坐标和二值可见性"
        }
        points[id] = Joint(x, y, c[k + 2] == "1")
    }
    return Frame(ms, aspect, points, c[2])
}

private class Counts {
    private var last: Decision? = null
    private var since: Long = 0
    private var spoken: String = ""
    private var speechMs: Long = -2200
    private var issues: Int = 0
    private var changes: Int = 0
    private var previousMs: Long = -1
    private var adjustment: String? = null
    private var corrections: Int = 0
    private var valid: Int = 0
    private var ready: Int = 0
    private var segments: Int = 0
    private var inside: Boolean = false
    private var matched: Boolean = false
    private var hits: Int = 0
    private var extras: Int = 0
    private var falseReady: Int = 0
    private var observed: Int = 0
    private var intervalStart: Long = 0
    private val delays: MutableList<Long> = mutableListOf()

    fun record(frame: Frame, d: Decision): Boolean {
        if (frame.ms - previousMs > 500) {
            adjustment = null
            since = frame.ms
        }
        previousMs = frame.ms
        if (d.state == "adjust") {
            if (adjustment != null && adjustment != d.message) changes++
            adjustment = d.message
        } else if (d.state != "observe") adjustment = null
        if (d.state != "invalid") valid++
        if (d.state == "observe") observed++
        if (frame.label == "1" && !inside) {
            segments++
            intervalStart = frame.ms
            matched = false
        }
        inside = frame.label == "1"
        if (d != last) {
            if (d.state == "ready") {
                ready++
                if (inside) {
                    if (matched) extras++ else {
                        hits++
                        delays.add(frame.ms - intervalStart)
                    }
                    matched = true
                } else if (frame.label == "0") falseReady++
            }
            if (spoken == READY_MESSAGE) spoken = ""
            since = frame.ms
            last = d
        }
        if (d.state == "observe" || frame.ms - since < 350 || frame.ms - speechMs < 2200 || spoken == d.message) return false
        spoken = d.message
        speechMs = frame.ms
        issues++
        if (d.state == "adjust") corrections++
        return true
    }

    fun summary(labelled: Boolean): String {
        val scores: String = if (labelled) "$hits,$falseReady,$extras,${segments-hits}" else "NA,NA,NA,NA"
        val delay: String = if (delays.isEmpty()) "NA" else delays.average().toString()
        return "$valid,$changes,$observed,$issues,$corrections,$ready,$scores,$delay"
    }
}

private fun digest(file: File): String = MessageDigest.getInstance("SHA-256")
    .digest(file.readBytes()).joinToString("") { "%02x".format(it) }

fun main(args: Array<String>) {
    require(args.size == 3 && args[0] in listOf("synthetic", "public", "private")) {
        "参数为 synthetic|public|private 输入.csv 新输出目录名"
    }
    val input: File = File(args[1])
    require(args[2].matches(Regex("[a-zA-Z0-9_-]+"))) { "输出名仅允许字母数字、下划线及短横线" }
    val lines: List<String> = input.readLines()
    require(lines.size >= 3 && lines.first().removePrefix("\uFEFF") == header) { "需要标准表头、目标和观测行，见实验说明" }
    val ref: Frame = parse(lines[1], 2)
    val target: Pose = requireNotNull(coordinates(ref)) { "目标必须正面且八点可见" }
    val proto: Features = checkNotNull(measure(ref.points, ref.aspect).pose)
    val android: Guidance? = if (proto.wrist.up in -0.15f..0.6f && proto.wrist.out in -0.35f..0.55f &&
        proto.elbow.out > 0.1f && proto.left.up < 0f) Guidance(proto) else null
    val frames: List<Frame> = lines.drop(2).mapIndexed { i, s -> parse(s, i + 3) }
    val labelled: Boolean = frames.first().label != "?"
    frames.forEachIndexed { i, f ->
        require((i == 0 || f.ms > frames[i-1].ms) && (f.label != "?") == labelled) {
            "行 ${i+3} 时间须递增且观测标签必须全有或全无"
        }
    }
    val output: File = File("build/replays/${args[0]}/${args[2]}")
    Files.createDirectories(output.parentFile.toPath())
    Files.createDirectory(output.toPath())
    val policies: Map<String, Trial> = mapOf(
        "max" to Trial(::Largest),
        "ordered" to Trial { Ordered(::proximal, ::approaching) },
        "no_dependency" to Trial { Ordered({ it }, ::approaching) },
        "no_trend" to Trial { Ordered(::proximal, { false }) }
    )
    val totals: MutableMap<String, Counts> = linkedMapOf()
    val errors: MutableList<Float> = mutableListOf()
    File(output, "frames.csv").bufferedWriter().use { writer ->
        writer.appendLine("ms,label,policy,state,message,sim_speech,e13,e14,e15,e16,excluded")
        for (frame: Frame in frames) {
            val pose: Pose? = coordinates(frame)
            val m: Measurement = measure(frame.points, frame.aspect)
            val reason: String = when {
                m.pose == null -> m.problem
                !frame.points[13].visible -> "请露出左肘"
                else -> ""
            }
            val diff: List<Delta> = if (pose == null) emptyList() else differences(pose, target)
            val values: String = if (pose == null) ",,," else diff.joinToString(",") { it.error.toString() }
            errors.addAll(diff.map { it.error })
            val rows: MutableMap<String, Decision> = policies.mapValues { it.value.update(frame.ms, pose, diff) }.toMutableMap()
            if (android != null) {
                val s: Step = android.update(m, frame.ms)
                val state: String = when {
                    m.pose == null -> "invalid"
                    s.hold == 100 -> "ready"
                    s.done == 3 -> "hold"
                    else -> "adjust"
                }
                rows["android"] = Decision(state, s.message)
            }
            rows["instant"] = Decision(if (pose == null) "invalid" else if (diff.all { it.error <= 0.18f }) "ready" else "outside", "")
            for ((name, d) in rows) {
                val speech: Boolean = totals.getOrPut(name) { Counts() }.record(frame, d)
                val distances: String = if (name == "android") ",,," else values
                val excluded: String = if (d.state == "invalid") reason else ""
                writer.appendLine("${frame.ms},${frame.label},$name,${d.state},${d.message},$speech,$distances,$excluded")
            }
        }
    }
    errors.sort()
    val stats: String = if (errors.isEmpty()) "NA,NA" else "${errors.average()},${errors[ceil(errors.size * 0.95).toInt()-1]}"
    File(output, "summary.csv").bufferedWriter().use { writer ->
        writer.appendLine("source,policy,frames,valid,switches,observe,sim_speech,sim_adjust,ready_events,hits,false_ready,extra,miss,mean_delay_ms,mean_error,p95_error")
        totals.forEach { (name, counts) ->
            val distances: String = if (name == "android") "NA,NA" else stats
            val row: String = "${args[0]},$name,${frames.size},${counts.summary(labelled)},$distances"
            writer.appendLine(row)
            println(row)
        }
    }
    File(output, "sha256.txt").bufferedWriter().use { writer ->
        writer.appendLine("input ${digest(input)}")
        val files: List<File> = checkNotNull(File("src/main/kotlin/lab").listFiles()).sortedBy { it.name } +
            File("../android/app/src/main/java/cn/portrait/guide/Guidance.kt")
        files.forEach { writer.appendLine("${it.name} ${digest(it)}") }
    }
    println(output.absolutePath)
}
