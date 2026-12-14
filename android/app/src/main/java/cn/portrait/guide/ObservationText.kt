package cn.portrait.guide

import java.util.Locale

internal fun observationText(frame: PoseFrame, features: PoseFeatures, guide: GuideOutput, fps: Float?, cost: Long?): String {
    val rate: String = fps?.let { decimal(it) + " FPS" } ?: "FPS 不可用"
    val timing: String = cost?.let { "$it ms" } ?: "耗时不可用"
    val seen: String = when (frame.status) {
        PoseStatus.DETECTED -> "有人 · ${frame.landmarks.count { it.visible }}/$LANDMARK_COUNT 点可靠"
        PoseStatus.NO_PERSON -> "未检测到人体"
        PoseStatus.INVALID -> "观测无效"
    }
    val selected: ActionDifference? = guide.selected
    val action: String = if (selected == null) "当前动作 —" else {
        "${selected.action.label} · 偏差 ${decimal(selected.normalizedError)}×阈值"
    }
    val movement: String = guide.trend?.label ?: "不可用"
    return listOf(
        "$rate · $timing", seen,
        "腕可见性  左 ${visibility(frame, 15)}  右 ${visibility(frame, 16)}",
        "可靠性  右肩 ${reliability(frame, 12)}  右肘 ${reliability(frame, 14)}  右髋 ${reliability(frame, 24)}",
        "肘角 2D/3D  左 ${angles(features.leftElbowAngle)}  右 ${angles(features.rightElbowAngle)}",
        "躯干倾斜 ${angle(features.torsoTiltDegrees)}",
        action,
        "${guide.state.label} · 稳定 ${guide.holdPercent}%",
        "趋势 $movement"
    ).joinToString("\n")
}

private fun visibility(frame: PoseFrame, index: Int): String =
    decimal(frame.landmarks.getOrNull(index)?.visibility)

private fun reliability(frame: PoseFrame, index: Int): String =
    decimal(frame.landmarks.getOrNull(index)?.reliability)

private fun angles(value: JointAngles): String = "${angle(value.imageDegrees)}/${angle(value.worldDegrees)}"

private fun angle(value: Float?): String = value?.let { String.format(Locale.ROOT, "%.0f°", it) } ?: "—"

private fun decimal(value: Float?): String = value?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "—"
