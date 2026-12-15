package cn.portrait.guide

import com.google.mediapipe.tasks.components.containers.Landmark
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

internal const val POSE_MODEL_ID: String = "pose_lite.task SHA256 59929e1d1ee9 / MediaPipe 0.10.32"

internal fun PoseLandmarkerResult.poseFrame(
    timeMs: Long, width: Int, height: Int, rotation: Int, source: PoseSource
): PoseFrame {
    val image: List<NormalizedLandmark> = landmarks().firstOrNull().orEmpty()
    if (image.isEmpty()) return PoseFrame(timeMs, width, height, rotation, source, PoseStatus.NO_PERSON, emptyList())
    if (image.size != LANDMARK_COUNT || image.any { !it.x().isFinite() || !it.y().isFinite() }) {
        return PoseFrame(timeMs, width, height, rotation, source, PoseStatus.INVALID, emptyList())
    }
    val world: List<Landmark> = worldLandmarks().firstOrNull().orEmpty()
    val samples: List<LandmarkSample> = image.mapIndexed { index, point ->
        val space: Landmark? = world.takeIf { it.size == LANDMARK_COUNT }?.get(index)
        val position: Vec3? = space?.let { Vec3(it.x(), it.y(), it.z()) }?.takeIf { it.finite }
        LandmarkSample(
            index, point.x(), point.y(), position,
            point.visibility().orElse(null).probability(), point.presence().orElse(null).probability(),
            space?.visibility()?.orElse(null).probability(), space?.presence()?.orElse(null).probability()
        )
    }
    return PoseFrame(timeMs, width, height, rotation, source, PoseStatus.DETECTED, samples)
}

private fun Float?.probability(): Float? = this?.takeIf { it in 0f..1f }
