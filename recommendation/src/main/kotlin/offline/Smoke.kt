package cn.portrait.guide

import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import java.awt.image.BufferedImage
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteExisting
import kotlin.io.path.readText
import kotlin.io.path.writeText

private fun syntheticSkeleton(id: String): String {
    val points: MutableList<String> = MutableList(33) { "[0,0,0,0,0,false]" }
    points[11] = "[0.65,0.25,0,0,0,true]"
    points[12] = "[0.35,0.25,0,0,0,true]"
    points[23] = "[0.65,0.65,0,0,0,true]"
    points[24] = "[0.35,0.65,0,0,0,true]"
    points[14] = "[0.20,0.45,0,0,0,true]"
    points[15] = "[0.65,0.80,0,0,0,true]"
    points[16] = "[0.35,0.60,0,0,0,true]"
    return """{"poseId":"$id","points":$points}"""
}

private fun sample(root: Path): Path {
    check(ImageIO.write(BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB), "png", root.resolve("blank.png").toFile()))
    val rows: List<String> = (1..7).map { i ->
        val id: String = "p$i"
        val requirement: String = if (i == 4) "space" else "rightHandFree"
        root.resolve("$id.json").writeText(syntheticSkeleton(id))
        """{"poseId":"$id","styles":["street"],"action":"右手扶腰","tags":["站姿"],
            "requirements":["$requirement","armsVisible"],"source":"synthetic","license":"test only",
            "image":"blank.png","skeleton":"$id.json"}"""
    }
    val file: Path = root.resolve("catalog.json")
    file.writeText("""{"catalogVersion":"c1","styleVersion":"s1","styles":{"street":"街拍"},"poses":$rows}""")
    return file
}

private fun response(vararg ids: String): String {
    val rows: List<String> = ids.map { """{"poseId":"$it","reason":"模拟依据"}""" }
    return """{"sceneEvidence":["模拟街道"],"styleId":"street","recommendations":$rows}"""
}

private fun expectInvalid(message: String, block: () -> Unit): Unit {
    try {
        block()
        error("Expected failure: $message")
    } catch (failure: IllegalArgumentException) {
        check(failure.message.orEmpty().contains(message)) { failure }
    }
}

/** Generates local fixtures only. No photos, model outputs or performance measurements. */
public fun main(): Unit {
    val root: Path = Path.of("build/synthetic").createDirectories()
    val file: Path = sample(root)
    val original: Catalog = loadCatalog(file)
    check(original.problems.isEmpty()) { original.problems }
    val context: Context = Context("session", "0", "request1", "c1", "s1", "initial")
    val sent: Request = Request(context, "example", 2, listOf("p2"), listOf("p3"), listOf("space"), "首次请求")
    root.resolve("context.json").writeText(json.toJson(context))
    root.resolve("request.json").writeText(json.toJson(sent))
    val input: Request = request(parse(json.toJson(sent)), original)
    val valid: String = response("p6", "p1")
    root.resolve("valid.json").writeText(valid)
    check(evaluate(original, input, context, valid).rawValid)
    root.resolve("p5.json").deleteExisting()
    val damaged: Catalog = loadCatalog(file)
    check(damaged.problems.keys == setOf("p5"))
    val mixed: String = response("x", "p6", "p6", "p2", "p3", "p4", "p5", "p1", "p7")
    val result: Result = evaluate(damaged, input, context, mixed)
    check(result.usable && !result.rawValid && result.accepted.map { it.poseId } == listOf("p6", "p1"))
    check(result.rejected.map { it.problem.substringBefore(":") } ==
        listOf("unknown", "duplicate", "completed", "excluded", "conflict", "Asset I/O", "over limit"))
    check(!evaluate(original, input, context, response("p4")).usable)
    expectInvalid("Stale response") { evaluate(original, input, context.copy(requestId = "retry"), "invalid") }
    expectInvalid("Unknown style") { evaluate(original, input, context, valid.replace("street", "other")) }
    expectInvalid("Expected fields") { evaluate(original, input, context, """{"shutter":true}""") }
    try {
        evaluate(original, input, context, "{")
        error("Malformed JSON accepted")
    } catch (failure: JsonSyntaxException) {
        check(!failure.message.isNullOrBlank())
    }
    root.resolve("p5.json").writeText(syntheticSkeleton("p5").replace("0.60", "0.15"))
    check(loadCatalog(file).problems.getValue("p5").contains("右手"))
    val duplicate: JsonObject = parse(file.readText())
    duplicate.getAsJsonArray("poses").add(duplicate.getAsJsonArray("poses")[0])
    val bad: Path = root.resolve("duplicate.json")
    bad.writeText(json.toJson(duplicate))
    expectInvalid("Duplicate pose") { loadCatalog(bad) }
    sample(root)
    root.resolve("mixed.json").writeText(mixed)
    println("Synthetic catalog, stale response, invalid assets, ordered filtering and failure checks passed")
}
