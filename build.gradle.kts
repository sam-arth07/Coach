plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.googleServices) apply false
    alias(libs.plugins.detekt)
}

// detekt and ktlint run once from the root over every module's sources, so a new
// module only needs adding to the detekt source list below.

detekt {
    source.setFrom("shared/src", "androidApp/src", "push/src")
    config.setFrom("config/detekt/detekt.yml")
    baseline = file("config/detekt/baseline.xml")
    buildUponDefaultConfig = true
    parallel = true
}

val ktlint by configurations.creating

dependencies {
    detektPlugins(libs.compose.rules.detekt)
    ktlint(libs.ktlint.cli) {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
}

val ktlintPatterns = listOf("**/*.kt", "**/*.kts", "!**/build/**")

tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Checks Kotlin formatting against .editorconfig."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(listOf("--relative") + ktlintPatterns)
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Fixes Kotlin formatting in place."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(listOf("--relative", "--format") + ktlintPatterns)
}
