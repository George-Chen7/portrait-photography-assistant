package cn.portrait.guide

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.sqrt

internal const val LANDMARK_COUNT: Int = 33
internal const val MIN_RELIABILITY: Float = 0.65f

internal enum class PoseStatus { DETECTED, NO_PERSON, INVALID }
internal enum class PoseSource { BACK_CAMERA, FRONT_CAMERA, REFERENCE }

internal data class Vec3(val x: Float, val y: Float, val z: Float) {
    val finite: Boolean get() = x.isFinite() && y.isFinite() && z.isFinite()
    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)
    fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z
    fun length(): Float = sqrt(dot(this))
}

/** Image x/y are fractions in the upright unmirrored crop. World coordinates are model estimates in meters. */
internal data class LandmarkSample(
    val index: Int,
    val x: Float,
    val y: Float,
    val world: Vec3?,
    val visibility: Float?,
    val presence: Float?,
    val worldVisibility: Float?,
    val worldPresence: Float?
) {
    val reliability: Float get() = if (x in 0f..1f && y in 0f..1f) {
        minOf(visibility ?: 0f, presence ?: 0f)
    } else 0f
    val visible: Boolean get() = reliability >= MIN_RELIABILITY
}

internal data class PoseFrame(
    val timeMs: Long,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val source: PoseSource,
    val status: PoseStatus,
    val landmarks: List<LandmarkSample>
) {
    init {
        require(timeMs >= 0L && width > 0 && height > 0 && rotationDegrees in setOf(0, 90, 180, 270)) {
            "无效姿态帧尺寸、旋转或时间"
        }
        require(if (status == PoseStatus.DETECTED) {
            landmarks.size == LANDMARK_COUNT && landmarks.withIndex().all { (i, p) ->
                p.index == i && p.x.isFinite() && p.y.isFinite() && p.world?.finite != false &&
                    isProbability(p.visibility) && isProbability(p.presence) &&
                    isProbability(p.worldVisibility) && isProbability(p.worldPresence)
            }
        } else landmarks.isEmpty()) { "姿态状态与关键点数据不一致" }
    }

    val aspect: Float get() = width.toFloat() / height
    val mirrorPreview: Boolean get() = source == PoseSource.FRONT_CAMERA
    fun joints(): List<Joint> = landmarks.map { Joint(it.x, it.y, it.visible) }
}

private fun isProbability(value: Float?): Boolean = value == null || value in 0f..1f

internal enum class PoseProblem(val message: String) {
    NONE(""),
    NO_PERSON("请面向镜头，露出双臂和腰部"),
    INVALID("姿态观测中断，请保持入镜"),
    TORSO_HIDDEN("请露出双肩和腰部"),
    TORSO_SMALL("请靠近镜头，正面站立"),
    NOT_FRONTAL("请正对镜头")
}

internal data class Reliable<T>(val value: T, val reliability: Float)
internal data class JointAngles(val imageDegrees: Float?, val worldDegrees: Float?)

internal data class PoseFeatures(
    val problem: PoseProblem,
    val rightWrist: Reliable<Offset2>?,
    val rightElbow: Reliable<Offset2>?,
    val leftWrist: Reliable<Offset2>?,
    val leftElbowAngle: JointAngles,
    val rightElbowAngle: JointAngles,
    val leftShoulderAngle: JointAngles,
    val rightShoulderAngle: JointAngles,
    val leftKneeAngle: JointAngles,
    val rightKneeAngle: JointAngles,
    val shoulderTiltDegrees: Float?,
    val torsoTiltDegrees: Float?,
    val torsoHeightUnits: Float?,
    val ankleSeparationTorsoUnits: Float?
) {
    fun armMeasurement(): Measurement {
        if (problem != PoseProblem.NONE) return Measurement(null, problem.message)
        val wrist: Reliable<Offset2> = rightWrist ?: return Measurement(null, "请露出右手腕")
        val elbow: Reliable<Offset2> = rightElbow ?: return Measurement(null, "请露出右肘")
        val left: Reliable<Offset2> = leftWrist ?: return Measurement(null, "请露出左手腕")
        return Measurement(Features(wrist.value, elbow.value, left.value), "")
    }
}

internal fun extractPoseFeatures(frame: PoseFrame): PoseFeatures {
    val points: List<LandmarkSample> = frame.landmarks
    val joints: List<Joint> = frame.joints()
    val torso: TorsoPlane? = torsoPlane(joints, frame.aspect)
    val usable: TorsoPlane? = torso?.takeIf { it.offset(12, 11).out >= 0.35f }
    val problem: PoseProblem = when {
        frame.status == PoseStatus.NO_PERSON -> PoseProblem.NO_PERSON
        frame.status == PoseStatus.INVALID -> PoseProblem.INVALID
        TORSO_POINTS.any { !points[it].visible } -> PoseProblem.TORSO_HIDDEN
        torso == null -> PoseProblem.TORSO_SMALL
        usable == null -> PoseProblem.NOT_FRONTAL
        else -> PoseProblem.NONE
    }

    fun offset(index: Int, origin: Int): Reliable<Offset2>? {
        if (usable == null || !points[index].visible) return null
        val confidence: Float = (TORSO_POINTS + index).minOf { points[it].reliability }
        return Reliable(usable.offset(index, origin), confidence)
    }

    fun angles(a: Int, b: Int, c: Int): JointAngles {
        val selected: List<LandmarkSample> = listOfNotNull(points.getOrNull(a), points.getOrNull(b), points.getOrNull(c))
        if (selected.size != 3 || selected.any { !it.visible }) return JointAngles(null, null)
        val image: List<Vec3> = selected.map { Vec3(it.x * frame.aspect, it.y, 0f) }
        val world: List<Vec3> = selected.filter {
            (it.worldVisibility ?: 0f) >= MIN_RELIABILITY && (it.worldPresence ?: 0f) >= MIN_RELIABILITY
        }.mapNotNull { it.world }
        return JointAngles(angleDegrees(image), if (world.size == 3) angleDegrees(world) else null)
    }

    val shoulderTilt: Float? = if (points.getOrNull(11)?.visible == true && points[12].visible) {
        val dx: Float = abs(points[12].x - points[11].x) * frame.aspect
        val dy: Float = points[12].y - points[11].y
        if (dx > 1e-6f) degrees(atan2(dy, dx)) else null
    } else null
    return PoseFeatures(
        problem, offset(16, 24), offset(14, 12), offset(15, 23),
        angles(11, 13, 15), angles(12, 14, 16), angles(23, 11, 13), angles(24, 12, 14),
        angles(23, 25, 27), angles(24, 26, 28),
        shoulderTilt, torso?.let { degrees(atan2(-it.x, -it.y)) },
        torso?.let { sqrt(it.length2) },
        if (usable != null && points[27].visible && points[28].visible) {
            usable.offset(27, 28).distance(Offset2(0f, 0f))
        } else null
    )
}

private fun degrees(radians: Float): Float = Math.toDegrees(radians.toDouble()).toFloat()

private fun angleDegrees(points: List<Vec3>): Float? {
    val a: Vec3 = points[0] - points[1]
    val b: Vec3 = points[2] - points[1]
    val product: Float = a.length() * b.length()
    if (!product.isFinite() || product < 1e-8f) return null
    val cosine: Float = a.dot(b) / product
    return if (cosine.isFinite()) degrees(acos(cosine.coerceIn(-1f, 1f))) else null
}
