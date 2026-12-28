plugins {
    // Swap this for your exact build-logic library plugin ID (e.g., "probase.android.library")
    id("composetemplate.android.library")
    id("composetemplate.android.hilt")
}

android {
    // Unique namespace for the mobile hardware/data layer
    namespace = "com.zoewave.probase.ashbike.mobile.data"
}

dependencies {
    // --- Shared Projects ---
    // Contains the RideTrackingEngine interface
    implementation(project(":applications:ashbike:data"))
    implementation(project(":applications:ashbike:database"))

    // Contains the LocationPoint domain model
    implementation(project(":applications:ashbike:model"))


    // Contains your HeartRateRepository for the BLE chest strap
    implementation(project(":core:data"))

    // --- Mobile Hardware Sensors (GMS) ---
    // This replaces the Wear OS Health Services library.
    // It provides FusedLocationProviderClient for the phone.
    // --- Maps & Location (For the Dashboard/Speedometer) ---
    implementation(libs.google.play.services.location)
    implementation(libs.google.maps.compose)

    // --- Coroutines ---
    implementation(libs.kotlinx.coroutines.core)
    api(libs.google.play.services.wearable)

    implementation((libs.kotlinx.coroutines.play.services))

    // --- Testing ---
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
