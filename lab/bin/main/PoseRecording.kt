package cn.portrait.guide

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.UUID
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class InvalidPoseRecording(message: String, cause: Throwable?) : IOException(message, cause)

private const val RECORD_VERSION: Int = 1
private const val MAX_LINE_CHARS: Int = 16_384
internal const val MAX_RECORD_MS: Long = 1_200_000L
internal const val MAX_RECORD_FRAMES: Int = 36_000
private const val MAX_RECORD_BYTES: Long = 384L * 1024 * 1024

internal data class RecordHeader(
    val id: UUID, val model: String, val policy: GuidePolicy, val parameters: String, val target: Features?
)

internal data class RecordedFrame(val pose: PoseFrame, val inferenceMs: Long?)

internal class PoseRecordStore(private val directory: File) {
    fun start(policy: GuidePolicy, target: Features?): PoseRecordWriter {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("无法创建应用内姿态记录目录")
        return PoseRecordWriter(directory, RecordHeader(UUID.randomUUID(), POSE_MODEL_ID, policy, GuideParameters.VERSION, target))
    }

    fun list(): List<File> {
        if (!directory.exists()) return emptyList()
        val files: Array<File> = directory.listFiles() ?: throw IOException("无法读取应用内姿态记录目录")
        return files.filter { it.isFile && it.extension == "jsonl" }.sortedByDescending(File::lastModified)
    }

    fun open(id: UUID): PoseRecordReader = PoseRecordReader(File(directory, "$id.jsonl"), id)
}

internal class PoseRecordWriter(directory: File, private val header: RecordHeader) {
    private val partial: File = File(directory, "${header.id}.part")
    private val completed: File = File(directory, "${header.id}.jsonl")
    private val output: BufferedWriter = partial.bufferedWriter()
    private var firstMs: Long? = null
    private var lastMs: Long = -1L
    var count: Int = 0
        private set

    init {
        try {
            output.write(encodeHeader(header).toString())
            output.newLine()
        } catch (error: IOException) {
            discardAfter(error)
            throw error
        }
    }

    /** The analyzer owns the writer. A full session is finalized before writing the next frame. */
    fun canAppend(frame: PoseFrame): Boolean =
        count < MAX_RECORD_FRAMES && frame.timeMs - (firstMs ?: frame.timeMs) <= MAX_RECORD_MS

    fun append(frame: PoseFrame, inferenceMs: Long?, guide: GuideOutput) {
        val start: Long = firstMs ?: frame.timeMs.also { firstMs = it }
        val relative: Long = frame.timeMs - start
        if (relative <= lastMs || !canAppend(frame)) throw IOException("无法写入姿态帧：会话时间异常或已达记录上限")
        val line: String = encodeFrame(frame, relative, inferenceMs, guide).toString()
        if (line.length > MAX_LINE_CHARS) throw IOException("姿态记录帧超过格式上限")
        output.write(line)
        output.newLine()
        lastMs = relative
        count++
    }

    fun finish(): Int {
        if (count == 0) {
            discard()
            return 0
        }
        try {
            output.write(JSONObject().put("type", "end").put("frames", count).toString())
            output.newLine()
            output.close()
            if (!partial.renameTo(completed)) throw IOException("无法完成姿态记录文件")
        } catch (error: IOException) {
            discardAfter(error)
            throw error
        }
        return count
    }

    fun discardAfter(error: IOException) {
        try {
            discard()
        } catch (cleanup: IOException) {
            error.addSuppressed(cleanup)
        }
    }

    private fun discard() {
        try {
            output.close()
        } finally {
            if (partial.exists() && !partial.delete()) throw IOException("无法清理未完成的姿态记录")
        }
    }
}

internal class PoseRecordReader(file: File, expectedId: UUID) : Closeable {
    private val input: BufferedReader
    val header: RecordHeader
    private var count: Int = 0
    private var lineNumber: Int = 0
    private var lastMs: Long = -1L
    private var ended: Boolean = false

    init {
        if (!file.isFile || file.length() !in 1L..MAX_RECORD_BYTES) {
            throw InvalidPoseRecording("姿态记录缺失、为空或超过大小上限", null)
        }
        input = file.bufferedReader()
        try {
            header = readHeader(readObject(), expectedId)
        } catch (error: IOException) {
            try {
                input.close()
            } catch (close: IOException) {
                error.addSuppressed(close)
            }
            throw error
        }
    }

    fun next(): RecordedFrame? {
        if (ended) return null
        val obj: JSONObject = readObject()
        try {
            if (obj.getString("type") == "end") {
                if (count == 0 || obj.getInt("frames") != count || input.read() != -1) corrupt("结束行或帧数不一致")
                ended = true
                return null
            }
            if (obj.getString("type") != "frame") corrupt("未知记录行")
            val encodedTime: Number = obj.get("ms") as? Number ?: corrupt("帧时间必须为整毫秒")
            if (encodedTime !is Int && encodedTime !is Long) corrupt("帧时间必须为整毫秒")
            val time: Long = encodedTime.toLong()
            if (count >= MAX_RECORD_FRAMES || time !in 0L..MAX_RECORD_MS ||
                time <= lastMs || (count == 0 && time != 0L)) corrupt("帧时间或数量不符合格式")
            val points: JSONArray = obj.getJSONArray("points")
            if (points.length() > LANDMARK_COUNT) corrupt("关键点数量超过上限")
            val landmarks: List<LandmarkSample> = List(points.length()) { index ->
                readLandmark(index, points.getJSONArray(index))
            }
            val source: PoseSource = PoseSource.valueOf(obj.getString("source"))
            if (source == PoseSource.REFERENCE) corrupt("记录帧缺少相机来源")
            val frame: PoseFrame = PoseFrame(time, obj.getInt("w"), obj.getInt("h"), obj.getInt("rotation"),
                source, PoseStatus.valueOf(obj.getString("status")), landmarks)
            val inference: Long? = if (obj.isNull("inference_ms")) null else obj.getLong("inference_ms")
            if (inference != null && inference < 0L) corrupt("推理耗时为负数")
            count++
            lastMs = time
            return RecordedFrame(frame, inference)
        } catch (error: JSONException) {
            corrupt("第 $lineNumber 行字段缺失或类型无效", error)
        } catch (error: IllegalArgumentException) {
            corrupt("第 $lineNumber 行姿态数据无效", error)
        }
    }

    override fun close(): Unit = input.close()

    private fun readObject(): JSONObject {
        lineNumber++
        val line: StringBuilder = StringBuilder()
        while (line.length <= MAX_LINE_CHARS) {
            val next: Int = input.read()
            if (next == -1) corrupt("文件在结束行前截断")
            if (next == '\n'.code) break
            line.append(next.toChar())
        }
        if (line.length > MAX_LINE_CHARS) corrupt("单行超过大小上限")
        return try {
            JSONObject(line.toString())
        } catch (error: JSONException) {
            corrupt("第 $lineNumber 行 JSON 无效", error)
        }
    }

    private fun readHeader(obj: JSONObject, expectedId: UUID): RecordHeader {
        try {
            if (obj.getString("type") != "header" || obj.getInt("version") != RECORD_VERSION) {
                corrupt("姿态记录版本不兼容")
            }
            val id: UUID = UUID.fromString(obj.getString("id"))
            if (id != expectedId) corrupt("记录文件名与会话编号不一致")
            if (!obj.has("target")) corrupt("记录缺少目标姿态字段")
            val target: Features? = if (obj.isNull("target")) null else {
                val arms: JSONArray = obj.getJSONArray("target")
                if (arms.length() != 3) corrupt("参考动作数量不正确")
                Features(readOffset(arms, 0), readOffset(arms, 1), readOffset(arms, 2))
            }
            return RecordHeader(id, obj.getString("model"), GuidePolicy.valueOf(obj.getString("policy")),
                obj.getString("parameters"), target)
        } catch (error: JSONException) {
            corrupt("姿态记录头缺少必要字段", error)
        } catch (error: IllegalArgumentException) {
            corrupt("姿态记录头字段无效", error)
        }
    }

    private fun readOffset(arms: JSONArray, index: Int): Offset2 {
        val values: JSONArray = arms.getJSONArray(index)
        if (values.length() != 2) corrupt("目标偏移缺少横向或纵向分量")
        val offset: Offset2 = Offset2(values.getDouble(0).toFloat(), values.getDouble(1).toFloat())
        if (!offset.out.isFinite() || !offset.up.isFinite()) corrupt("目标偏移不是有限数值")
        return offset
    }

    private fun readLandmark(index: Int, array: JSONArray): LandmarkSample {
        if (array.length() != 7) corrupt("关键点字段数量与格式不符")
        val position: Vec3? = if (array.isNull(4)) null else {
            val world: JSONArray = array.getJSONArray(4)
            if (world.length() != 3) corrupt("世界坐标需要三个分量")
            Vec3(world.getDouble(0).toFloat(), world.getDouble(1).toFloat(), world.getDouble(2).toFloat())
        }
        return LandmarkSample(index, array.getDouble(0).toFloat(), array.getDouble(1).toFloat(), position,
            array.optionalFloat(2), array.optionalFloat(3), array.optionalFloat(5), array.optionalFloat(6))
    }

    private fun corrupt(reason: String): Nothing = corrupt(reason, null)

    private fun corrupt(reason: String, cause: Throwable?): Nothing = throw InvalidPoseRecording(reason, cause)
}

private fun JSONArray.optionalFloat(index: Int): Float? = if (isNull(index)) null else getDouble(index).toFloat()

private fun encodeHeader(header: RecordHeader): JSONObject {
    val target: Features? = header.target
    val encoded: JSONArray? = target?.let {
        JSONArray().put(encodeOffset(it.wrist)).put(encodeOffset(it.elbow)).put(encodeOffset(it.left))
    }
    return JSONObject().put("type", "header").put("version", RECORD_VERSION).put("id", header.id.toString())
        .put("model", header.model).put("policy", header.policy.name).put("parameters", header.parameters)
        .put("target", encoded ?: JSONObject.NULL)
}

private fun encodeOffset(value: Offset2): JSONArray =
    JSONArray().put(value.out.toDouble()).put(value.up.toDouble())

private fun encodeFrame(frame: PoseFrame, relative: Long, inferenceMs: Long?, guide: GuideOutput): JSONObject {
    val points: JSONArray = JSONArray()
    for (point: LandmarkSample in frame.landmarks) {
        val space: JSONArray? = point.world?.let { JSONArray().put(it.x.toDouble()).put(it.y.toDouble()).put(it.z.toDouble()) }
        points.put(JSONArray().put(point.x.toDouble()).put(point.y.toDouble())
            .put(point.visibility?.toDouble() ?: JSONObject.NULL).put(point.presence?.toDouble() ?: JSONObject.NULL)
            .put(space ?: JSONObject.NULL).put(point.worldVisibility?.toDouble() ?: JSONObject.NULL)
            .put(point.worldPresence?.toDouble() ?: JSONObject.NULL))
    }
    return JSONObject().put("type", "frame").put("ms", relative).put("w", frame.width).put("h", frame.height)
        .put("rotation", frame.rotationDegrees).put("source", frame.source.name).put("status", frame.status.name)
        .put("points", points).put("inference_ms", inferenceMs ?: JSONObject.NULL)
        .put("guide_state", guide.state.name).put("command", guide.command?.text ?: JSONObject.NULL)
}
