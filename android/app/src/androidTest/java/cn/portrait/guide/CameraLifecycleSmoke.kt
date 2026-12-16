package cn.portrait.guide

import android.Manifest
import android.app.Instrumentation
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Button
import androidx.lifecycle.Lifecycle
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

private data class CameraState(
    val lifecycle: Lifecycle.State,
    val front: Boolean,
    val shutterEnabled: Boolean,
    val flipEnabled: Boolean,
    val displayedMs: Long?
)

private fun MainActivity.cameraState(): CameraState = CameraState(
    lifecycle.currentState,
    findViewById<SkeletonView>(R.id.skeleton).mirrored,
    findViewById<Button>(R.id.shutter).isEnabled,
    findViewById<Button>(R.id.flip).isEnabled,
    lastDisplayedFrameMs
)

private fun onCameraUi(action: () -> CameraState): CameraState {
    val task: FutureTask<CameraState> = FutureTask<CameraState> { action() }
    check(Handler(Looper.getMainLooper()).post(task)) { "主线程未接收相机检查任务" }
    try {
        return task.get(5L, TimeUnit.SECONDS)
    } catch (error: TimeoutException) {
        task.cancel(false)
        throw IllegalStateException("相机界面超过 5 秒未响应", error)
    }
}

private fun MainActivity.awaitCamera(stage: String, ready: (CameraState) -> Boolean): CameraState {
    val deadline: Long = SystemClock.elapsedRealtime() + 15_000L
    var state: CameraState
    do {
        state = onCameraUi { cameraState() }
        if (ready(state)) return state
        SystemClock.sleep(100L)
    } while (SystemClock.elapsedRealtime() < deadline)
    error("相机检查超时 stage=$stage state=$state")
}

private fun MainActivity.awaitFrames(stage: String, front: Boolean): CameraState {
    var previous: Long = -1L
    var samples: Int = 0
    return awaitCamera(stage) { state ->
        val timestamp: Long? = state.displayedMs
        if (state.lifecycle != Lifecycle.State.RESUMED || !state.shutterEnabled ||
            !state.flipEnabled || state.front != front || timestamp == null) {
            samples = 0
        } else if (timestamp > previous) {
            previous = timestamp
            samples++
        }
        samples >= 5
    }
}

/** Run on the instrumentation thread with the device unlocked and permissions already granted. */
internal fun Instrumentation.runCameraLifecycleSmoke(): String {
    check(Looper.myLooper() != Looper.getMainLooper()) { "相机测试不可阻塞主线程" }
    check(targetContext.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
        "请先授予相机权限"
    }
    if (Build.VERSION.SDK_INT < 29) {
        check(targetContext.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            "Android 9 及更早版本请先授予应用存储权限"
        }
    }
    val launch: Intent = Intent(targetContext, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val monitor: Instrumentation.ActivityMonitor = addMonitor(MainActivity::class.java.name, null, false)
    val camera: MainActivity = try {
        targetContext.startActivity(launch)
        checkNotNull(monitor.waitForActivityWithTimeout(10_000L) as? MainActivity) { "取景页启动超时" }
    } finally {
        removeMonitor(monitor)
    }
    try {
        val initial: CameraState = camera.awaitCamera("startup") { it.flipEnabled && it.shutterEnabled }
        var state: CameraState = camera.awaitFrames("initial", initial.front)
        repeat(4) { index ->
            val next: Boolean = !state.front
            onCameraUi {
                val flip: Button = camera.findViewById(R.id.flip)
                check(flip.isEnabled && flip.performClick()) { "镜头切换按钮不可用" }
                camera.cameraState()
            }
            state = camera.awaitFrames("flip-$index", next)
            if (index < 2) {
                onCameraUi {
                    check(camera.moveTaskToBack(true)) { "取景页无法进入后台" }
                    camera.cameraState()
                }
                camera.awaitCamera("background-$index") {
                    it.lifecycle == Lifecycle.State.CREATED && !it.shutterEnabled &&
                        !it.flipEnabled && it.displayedMs == null
                }
                targetContext.startActivity(launch)
                state = camera.awaitFrames("resume-$index", next)
            }
        }
        check(state.front == initial.front) { "最终镜头与初始镜头不一致" }
        return "flips=4 resumes=2 min_distinct_frames_per_stage=5"
    } finally {
        onCameraUi {
            camera.finish()
            camera.cameraState()
        }
        camera.awaitCamera("finish") { it.lifecycle == Lifecycle.State.DESTROYED }
    }
}
