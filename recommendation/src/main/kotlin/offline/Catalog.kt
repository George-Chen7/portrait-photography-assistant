package cn.portrait.guide

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.Strictness
import java.awt.image.BufferedImage
import java.io.IOException
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.io.path.readText

internal val json: Gson = GsonBuilder().setStrictness(Strictness.STRICT).create()

internal fun parse(text: String): JsonObject {
    val value: JsonElement? = json.fromJson(text, JsonElement::class.java)
    require(value != null && value.isJsonObject) { "Expected JSON object" }
    return value.asJsonObject
}

internal fun JsonObject.fields(vararg expected: String): Unit {
    require(keySet() == expected.toSet()) { "Expected fields ${expected.toList()}, got ${keySet()}" }
}

internal fun JsonElement.string(field: String): String {
    require(isJsonPrimitive && asJsonPrimitive.isString && asString.isNotBlank()) { "Invalid text: $field" }
    return asString
}

internal fun JsonObject.text(key: String): String = requireNotNull(get(key)) { "Missing $key" }.string(key)

internal fun JsonObject.items(key: String): List<JsonElement> {
    require(get(key)?.isJsonArray == true) { "Expected array: $key" }
    return getAsJsonArray(key).toList()
}

internal fun JsonObject.strings(key: String): List<String> = items(key).map { it.string(key) }

internal data class Candidate(
    val poseId: String, val styles: List<String>, val action: String,
    val tags: List<String>, val requirements: List<String>
)
internal data class Catalog(
    val catalogVersion: String, val styleVersion: String, val styles: Map<String, String>,
    val poses: Map<String, Candidate>, val problems: Map<String, String>
)

private fun asset(root: Path, name: String): Path {
    val path: Path = root.resolve(name).normalize()
    require(path.startsWith(root) && path.toRealPath().startsWith(root)) { "Outside catalog: $name" }
    return path
}

private fun coordinate(value: JsonElement): Float {
    require(value.isJsonPrimitive && value.asJsonPrimitive.isNumber && value.asFloat.isFinite()) {
        "Expected finite numeric coordinate"
    }
    return value.asFloat
}

/** MediaPipe order. Each row holds normalized x/y, world x/y/z in metres, then visibility decision. */
private fun checkTarget(root: Path, row: JsonObject): Unit {
    val image: BufferedImage = requireNotNull(ImageIO.read(asset(root, row.text("image")).toFile())) { "Unreadable image" }
    val skeleton: JsonObject = parse(asset(root, row.text("skeleton")).readText())
    skeleton.fields("poseId", "points")
    require(skeleton.text("poseId") == row.text("poseId")) { "Skeleton ID mismatch" }
    val points: List<Joint> = skeleton.items("points").mapIndexed { i, point ->
        require(point.isJsonArray && point.asJsonArray.size() == 6) { "Invalid point $i" }
        val values: List<JsonElement> = point.asJsonArray.toList()
        val xyz: List<Float> = values.take(5).map(::coordinate)
        require(values.last().isJsonPrimitive && values.last().asJsonPrimitive.isBoolean) { "Invalid visibility $i" }
        val visible: Boolean = values.last().asBoolean
        require(!visible || (xyz[0] in 0f..1f && xyz[1] in 0f..1f)) { "Visible point outside image: $i" }
        Joint(xyz[0], xyz[1], visible)
    }
    require(points.size == 33) { "Expected 33 landmarks" }
    val measurement: Measurement = measure(points, image.width.toFloat() / image.height)
    val features: Features = requireNotNull(measurement.pose) { measurement.problem }
    val problem: String? = armReferenceProblem(features)
    require(problem == null) { problem.toString() }
}

internal fun loadCatalog(path: Path): Catalog {
    val root: Path = path.toRealPath().parent
    val data: JsonObject = parse(path.readText())
    data.fields("catalogVersion", "styleVersion", "styles", "poses")
    require(data.get("styles").isJsonObject) { "Expected style dictionary" }
    val styles: Map<String, String> = data.getAsJsonObject("styles").entrySet().associate {
        require(it.key.isNotBlank()) { "Empty style ID" }
        it.key to it.value.string(it.key)
    }
    val problems: MutableMap<String, String> = mutableMapOf()
    val poses: MutableMap<String, Candidate> = mutableMapOf()
    for (element: JsonElement in data.items("poses")) {
        require(element.isJsonObject) { "Expected pose object" }
        val row: JsonObject = element.asJsonObject
        row.fields("poseId", "styles", "action", "tags", "requirements", "source", "license", "image", "skeleton")
        val id: String = row.text("poseId")
        require(id !in poses) { "Duplicate pose: $id" }
        val candidate: Candidate = Candidate(id, row.strings("styles"), row.text("action"),
            row.strings("tags"), row.strings("requirements"))
        require(candidate.styles.isNotEmpty() && candidate.styles.all(styles::containsKey)) { "$id: invalid style" }
        require(candidate.tags.isNotEmpty() && candidate.requirements.isNotEmpty()) { "$id: missing tags or requirements" }
        row.text("source")
        row.text("license")
        poses[id] = candidate
        try {
            checkTarget(root, row)
        } catch (error: IOException) {
            problems[id] = "Asset I/O: ${error.message}"
        } catch (error: IllegalArgumentException) {
            problems[id] = "Invalid target: ${error.message}"
        } catch (error: JsonParseException) {
            problems[id] = "Skeleton JSON: ${error.message}"
        }
    }
    require(poses.isNotEmpty()) { "Empty catalog" }
    return Catalog(data.text("catalogVersion"), data.text("styleVersion"), styles, poses, problems)
}
