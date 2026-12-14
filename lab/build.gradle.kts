plugins {
    kotlin("jvm") version "2.2.10"
    application
}

repositories { mavenCentral() }
kotlin {
    jvmToolchain(17)
    sourceSets.main {
        kotlin.srcDir("../android/app/src/main/java/cn/portrait/guide")
        kotlin.include("Guidance.kt", "lab/*.kt")
    }
}
application { mainClass.set("cn.portrait.guide.ReplayKt") }
