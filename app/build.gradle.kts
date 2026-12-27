plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val releaseKeystore: String? = System.getenv("RELEASE_KEYSTORE_FILE")
val releaseVersion: String? = System.getenv("RELEASE_VERSION")

// 2026.12.1 becomes 202612001.
fun versionCodeOf(version: String): Int {
    val (year, month, counter) = version.split(".").map(String::toInt)
    require(counter in 1..999) { "Release counter out of range 1-999: $version" }
    return year * 100_000 + month * 1_000 + counter
}

android {
    namespace = "io.cosson.bonsdachat"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.cosson.bonsdachat"
        minSdk = 35
        targetSdk = 37
        versionCode = releaseVersion?.let(::versionCodeOf) ?: 1
        versionName = releaseVersion ?: "dev"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = "release"
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        release {
            // Null without the keystore, which leaves the APK unsigned.
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.zxing.core)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
