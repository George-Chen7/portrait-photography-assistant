plugins {
    kotlin("jvm") version "2.2.10"
    application
}

repositories { mavenCentral() }
dependencies { implementation("org.json:json:20250517") }
kotlin {
    jvmToolchain(17)
    sourceSets.main {
        kotlin.srcDir("../android/app/src/main/java/cn/portrait/guide")
        kotlin.include("Guidance.kt", "PoseFeatures.kt", "MotionGuidance.kt",
            "PoseRecording.kt", "ReplayMetrics.kt", "lab/*.kt")
    }
}
application { mainClass.set("cn.portrait.guide.ReplayKt") }

tasks.register<JavaExec>("verifyGuidance") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.portrait.guide.GuidanceSmokeKt")
}

tasks.register<JavaExec>("batchGuidance") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.portrait.guide.BatchGuidanceKt")
}

tasks.register<JavaExec>("stressGuidance") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.portrait.guide.GuidanceStressKt")
}

tasks.register<JavaExec>("sweepGuidance") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.portrait.guide.GuidanceSweepKt")
    maxHeapSize = "128m"
}

tasks.register<JavaExec>("occlusionGuidance") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.portrait.guide.OcclusionGuidanceKt")
    maxHeapSize = "128m"
}
