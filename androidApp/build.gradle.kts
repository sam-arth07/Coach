import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import org.gradle.kotlin.dsl.debugImplementation
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)
}

googleServices {
    // Without the file the app builds and runs with push notifications off.
    missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(libs.androidx.material3)
    implementation(projects.shared)
    implementation(libs.clerk.android.api)
    implementation("com.composables:icons-feather-cmp:2.2.1")
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    debugImplementation(libs.pluto)
    releaseImplementation(libs.pluto.no.op)
    debugImplementation(libs.bundle.core)
    releaseImplementation(libs.bundle.core.no.op)
    debugImplementation(libs.leak.canary)
}

// The release workflow passes the version, taken from the release tags. Other builds are 0.0.0.
val appVersion = providers.gradleProperty("appVersion").getOrElse("0.0.0")

/** 1.2.3 becomes 1002003, so a newer version always has a higher code. Android refuses downgrades. */
fun versionCodeOf(version: String): Int {
    val parts = version.split(".").map { it.toInt() }
    require(parts.size == 3 && parts.drop(1).all { it < 1000 }) { "Not a version like 1.2.3: $version" }
    return parts.fold(0) { code, part -> code * 1000 + part }.coerceAtLeast(1)
}

android {
    namespace = "com.example.coach"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.coach"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = versionCodeOf(appVersion)
        versionName = appVersion
        multiDexEnabled = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
