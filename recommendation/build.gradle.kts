plugins {
    kotlin("jvm") version "2.2.10"
    application
}

repositories { mavenCentral() }
dependencies { implementation("com.google.code.gson:gson:2.11.0") }

kotlin {
    jvmToolchain(17)
    sourceSets.main {
        kotlin.srcDir("../android/app/src/main/java/cn/portrait/guide")
        kotlin.include("Guidance.kt", "offline/*.kt")
    }
}
application { mainClass.set("cn.portrait.guide.OfflineKt") }

tasks.register<JavaExec>("verifyRecommendation") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("cn.portrait.guide.SmokeKt")
}
