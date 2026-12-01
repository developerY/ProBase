plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.hilt")
}

android {
    namespace = "com.zoewave.probase.goswift.data"
}

dependencies {
    implementation(project(":applications:goswift:model"))
    implementation(project(":applications:goswift:database"))
    implementation(libs.androidx.health.connect.client)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
}
