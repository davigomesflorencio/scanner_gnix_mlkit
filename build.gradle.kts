// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.spotless)
}

spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint().editorConfigOverride(mapOf("ktlint_standard_max-line-length" to "disabled"))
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
