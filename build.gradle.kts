// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.spotless)
}

spotless {
    // only files changed against main are checked, so legacy code does not block PRs
    ratchetFrom("origin/main")
    kotlin {
        target("app/src/**/*.kt")
        ktlint()
    }
}

tasks.register("checkFileLength") {
    group = "verification"
    description = "Fails when a Kotlin file has more than 500 lines."
    val max = 500
    val files = fileTree("app/src") { include("**/*.kt") }
    doLast {
        val tooLong = files.filter { it.readLines().size > max }.map { it.path }
        check(tooLong.isEmpty()) { "Kotlin files over $max lines:\n" + tooLong.joinToString("\n") }
    }
}
