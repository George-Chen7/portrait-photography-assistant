plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "cn.portrait.guide"
    compileSdk = 36
    defaultConfig {
        applicationId = "cn.portrait.guide"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "cn.portrait.guide.PoseRecordSmoke"
    }
}

dependencies {
    implementation("androidx.activity:activity:1.13.0")
    implementation("androidx.camera:camera-camera2:1.5.2")
    implementation("androidx.camera:camera-lifecycle:1.5.2")
    implementation("androidx.camera:camera-view:1.5.2")
    implementation("com.google.mediapipe:tasks-vision:0.10.32")
}
