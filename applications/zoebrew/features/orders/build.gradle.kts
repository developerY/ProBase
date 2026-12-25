plugins {
    id("composetemplate.android.library.compose")
    id("composetemplate.android.hilt")
}

android {
    namespace = "com.zoewave.probase.zoebrew.features.orders"
}

dependencies {
    testImplementation(project(":applications:zoebrew:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)

    implementation(project(":applications:zoebrew:model"))
    implementation(project(":applications:zoebrew:data"))
    implementation(project(":applications:zoebrew:designsystem"))
    implementation(project(":core:ui"))

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.gms.play.services.code.scanner)
}
