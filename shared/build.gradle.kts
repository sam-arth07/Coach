import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.koin.compiler)
    kotlin("plugin.serialization") version "2.4.0"
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    androidLibrary {
        namespace = "com.example.coach.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.clerk.android.api)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.datetime)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.compose.viewmodel.navigation)
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)

            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.jetbrains.lifecycle.viewmodelNavigation3)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.logging)
            implementation(libs.multiplatform.settings.no.arg)

            // Peekaboo for Camera & Gallery
            implementation(libs.peekaboo.ui)
            implementation(libs.peekaboo.image.picker)

            api("com.composables:icons-bootstrap-fill-cmp:2.2.1")
            api("com.composables:icons-bootstrap-outline-cmp:2.2.1")
            api("com.composables:icons-codicons-cmp:2.2.1")
            api("com.composables:icons-feather-cmp:2.2.1")
            api("com.composables:icons-font-awesome-solid-cmp:2.2.1")
            api("com.composables:icons-font-awesome-regular-cmp:2.2.1")
            api("com.composables:icons-font-awesome-brands-cmp:2.2.1")

            api("com.composables:icons-heroicons-outline-cmp:2.2.1")
            api("com.composables:icons-heroicons-solid-cmp:2.2.1")
            api("com.composables:icons-heroicons-mini-cmp:2.2.1")
            api("com.composables:icons-heroicons-micro-cmp:2.2.1")
            api("com.composables:icons-lucide-cmp:2.2.1")
            api("com.composables:icons-material-icons-filled-cmp:2.2.1")
            api("com.composables:icons-material-icons-outlined-cmp:2.2.1")
            api("com.composables:icons-material-icons-rounded-cmp:2.2.1")
            api("com.composables:icons-material-icons-sharp-cmp:2.2.1")
            api("com.composables:icons-material-icons-twotone-cmp:2.2.1")

            api("com.composables:icons-material-symbols-outlined-cmp:2.2.1")
            api("com.composables:icons-material-symbols-rounded-cmp:2.2.1")
            api("com.composables:icons-material-symbols-sharp-cmp:2.2.1")
            api("com.composables:icons-material-symbols-outlined-filled-cmp:2.2.1")
            api("com.composables:icons-material-symbols-rounded-filled-cmp:2.2.1")
            api("com.composables:icons-material-symbols-sharp-filled-cmp:2.2.1")
            api("com.composables:icons-radix-cmp:2.2.1")
            api("com.composables:icons-tabler-outline-cmp:2.2.1")
            api("com.composables:icons-tabler-filled-cmp:2.2.1")
            // adds theming APIs
            implementation(libs.composeunstyled.theming)

            // add the component modules you use
            implementation(libs.composeunstyled.button)
            implementation(libs.composeunstyled.text.field)

            // adds themes for native look and feel
            implementation(libs.composeunstyled.platformtheme)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}
