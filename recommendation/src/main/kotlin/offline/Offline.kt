package cn.portrait.guide

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.nio.file.Path
import kotlin.io.path.readText

internal data class Context(
    val sessionId: String, val targetVersion: String, val requestId: String,
    val catalogVersion: String, val styleVersion: String, val reason: String
)
internal data class Request(
    val context: Context, val sceneId: String, val count: Int, val completed: List<String>,
    val excluded: List<String>, val unavailable: List<String>, val summary: String
)
internal data class Choice(val poseId: String, val reason: String)
internal data class Rejection(val poseId: String, val problem: String)
internal data class Result(
    val sceneEvidence: List<String>, val styleId: String, val accepted: List<Choice>,
    val rejected: List<Rejection>, val rawValid: Boolean, val usable: Boolean
)

private fun context(data: JsonObject): Context {
    data.fields("sessionId", "targetVersion", "requestId", "catalogVersion", "styleVersion", "reason")
    return Context(data.text("sessionId"), data.text("targetVersion"), data.text("requestId"),
        data.text("catalogVersion"), data.text("styleVersion"), data.text("reason"))
}

internal fun request(data: JsonObject, catalog: Catalog): Request {
    data.fields("context", "sceneId", "count", "completed", "excluded", "unavailable", "summary")
    require(data.get("context").isJsonObject) { "Missing context" }
    val saved: Context = context(data.getAsJsonObject("context"))
    require(saved.catalogVersion == catalog.catalogVersion && saved.styleVersion == catalog.styleVersion) {
        "Request and catalog versions differ"
    }
    val count: Int = requireNotNull(data.get("count").toString().toIntOrNull()) { "Expected integer count" }
    require(count > 0) { "Count must be positive" }
    return Request(saved, data.text("sceneId"), count, data.strings("completed"),
        data.strings("excluded"), data.strings("unavailable"), data.text("summary"))
}

/** Only confirmed absent capabilities belong in unavailable. Unknown facts do not establish conflicts. */
internal fun evaluate(catalog: Catalog, sent: Request, current: Context, response: String): Result {
    require(sent.context == current) { "Stale response: ${sent.context.requestId}" }
    val data: JsonObject = parse(response)
    data.fields("sceneEvidence", "styleId", "recommendations")
    val evidence: List<String> = data.strings("sceneEvidence")
    require(evidence.isNotEmpty()) { "Missing scene evidence" }
    val style: String = data.text("styleId")
    require(style in catalog.styles) { "Unknown style: $style" }
    val accepted: MutableList<Choice> = mutableListOf()
    val rejected: MutableList<Rejection> = mutableListOf()
    val seen: MutableSet<String> = mutableSetOf()
    for (element: JsonElement in data.items("recommendations")) {
        require(element.isJsonObject) { "Expected recommendation object" }
        val row: JsonObject = element.asJsonObject
        row.fields("poseId", "reason")
        val id: String = row.text("poseId")
        val choice: Choice = Choice(id, row.text("reason"))
        val pose: Candidate? = catalog.poses[id]
        val problem: String? = when {
            pose == null -> "unknown"
            !seen.add(id) -> "duplicate"
            id in sent.completed -> "completed"
            id in sent.excluded -> "excluded"
            id in catalog.problems -> catalog.problems.getValue(id)
            style !in pose.styles -> "style mismatch"
            pose.requirements.any(sent.unavailable::contains) -> "conflict: ${pose.requirements.intersect(sent.unavailable.toSet())}"
            accepted.size >= sent.count -> "over limit"
            else -> null
        }
        if (problem == null) accepted.add(choice) else rejected.add(Rejection(id, problem))
    }
    return Result(evidence, style, accepted, rejected, rejected.isEmpty() && accepted.size == sent.count, accepted.isNotEmpty())
}

/** Only metadata for the model. Pair with an authorized local scene separately. */
private fun payload(catalog: Catalog, sent: Request): JsonObject {
    val data: JsonObject = json.toJsonTree(sent).asJsonObject
    data.remove("context")
    data.remove("sceneId")
    data.add("styles", json.toJsonTree(catalog.styles))
    data.add("candidates", json.toJsonTree(catalog.poses.values.filter { it.poseId !in catalog.problems }))
    return data
}

public fun main(args: Array<String>): Unit {
    require(args.size in listOf(1, 2, 4)) { "catalog.json [request.json [current-context.json response.json]]" }
    val catalog: Catalog = loadCatalog(Path.of(args[0]))
    if (args.size == 1) {
        require(catalog.problems.isEmpty()) { json.toJson(catalog.problems) }
        println("Valid poses: ${catalog.poses.size}")
        return
    }
    val sent: Request = request(parse(Path.of(args[1]).readText()), catalog)
    if (args.size == 2) {
        require(catalog.problems.isEmpty()) { json.toJson(catalog.problems) }
        println(json.toJson(payload(catalog, sent)))
        return
    }
    val current: Context = context(parse(Path.of(args[2]).readText()))
    val result: Result = evaluate(catalog, sent, current, Path.of(args[3]).readText())
    println(json.toJson(result))
    require(result.usable) { "No valid recommendation" }
}
