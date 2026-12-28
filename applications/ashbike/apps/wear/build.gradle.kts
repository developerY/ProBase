plugins {
    // ✅ 1. Apply Convention Plugins
    id("composetemplate.android.application")
    id("composetemplate.android.application.compose")
    id("composetemplate.android.hilt")
    id("composetemplate.android.application.firebase")

    // ✅ 2. Specific Plugins for Wear
    alias(libs.plugins.ksp) // Explicitly needed for Room
}

apply(from = "../release-signing.gradle.kts")
val releaseCredentials: Map<String, String>? by extra
val localRelease: Boolean by extra

android {
    namespace = "com.zoewave.probase.ashbike.wear"

    defaultConfig {
        applicationId = "com.zoewave.probase.ashbike"
        versionCode = 2
        versionName = "0.0.1"

        // Wear OS specifically needs minSdk 30 for Health Services
        minSdk = 35
    }

    // ✅ 3. Signing: see release-signing.gradle.kts for where the key comes from
    signingConfigs {
        releaseCredentials?.let { credentials ->
            create("release") {
                storeFile = file(credentials.getValue("RELEASE_STORE_FILE"))
                storePassword = credentials.getValue("RELEASE_STORE_PASSWORD")
                keyAlias = credentials.getValue("RELEASE_KEY_ALIAS")
                keyPassword = credentials.getValue("RELEASE_KEY_PASSWORD")
            }
        }
    }

    // ✅ 3. Build Types
    // (Minification/ProGuard is already handled by your Convention Plugin)
    buildTypes {
        getByName("release") {
            signingConfig = when {
                releaseCredentials != null -> signingConfigs.getByName("release")
                localRelease -> signingConfigs.getByName("debug")
                else -> null // checkReleaseSigning stops the build
            }
        }
    }

    // ✅ 4. Wear Specific SDK Old and not needed
    // useLibrary("android.wear")

    // Enable Build Config if you need it (disabled by default in AGP 9)
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    // --- Project Modules ---
    // Share the exact same logic/database as Mobile!
    implementation(project(":applications:ashbike:features:main"))
    implementation(project(":applications:ashbike:model"))
    implementation(project(":applications:ashbike:database"))

    // module
    implementation(project(":applications:ashbike:apps:wear:features:home"))
    implementation(project(":applications:ashbike:apps:wear:features:rides"))
    implementation(project(":applications:ashbike:apps:wear:features:settings"))
    implementation(project(":applications:ashbike:apps:wear:data"))

    // Core
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:util"))

    // --- Wear OS Specifics ---

    // Health Services (Tracking rides)
    implementation(libs.androidx.health.wear.services.client)

    // Ongoing Activity (The running icon)
    implementation(libs.androidx.wear.ongoing)

    // UI & Navigation
    implementation(libs.androidx.navigation3.runtime) // Core state/list logic
    implementation(libs.androidx.wear.compose.navigation3) // Wear-specific swipe-to-dismiss UI
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)

    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.compose.material.icons.extended)

    // Google Services
    implementation(libs.google.play.services.wearable)

    // Horologist (Google's "Jetpack" for Wear)
    implementation(libs.horologist.compose.tools)
    implementation(libs.horologist.tiles)

    // Tiles & Complications
    implementation(libs.androidx.tiles)
    implementation(libs.androidx.protolayout.material3)
    implementation(libs.androidx.watchface.complications.data.source.ktx)

    // Permissions
    implementation(libs.google.accompanist.permissions)

    // --- Standard Android Components ---

    // Hilt (Navigation Compose integration)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.ui)

    // Room (Local Database)
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)

    // Lifecycle
    implementation(libs.androidx.lifecycle.service)

    // Note: Core Compose, Hilt, and KTX are added automatically by plugins

    // Testing & Debug
    testImplementation(libs.junit)
    //debugImplementation(libs.androidx.ui.tooling)
    //debugImplementation(libs.androidx.ui.test.manifest)
    debugImplementation(libs.androidx.tiles.tooling)
}

// WearManifestTest reads the merged manifest, so build it first.
tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn("processDebugMainManifest")
    inputs.files(layout.buildDirectory.dir("intermediates/merged_manifest/debug"))
}
