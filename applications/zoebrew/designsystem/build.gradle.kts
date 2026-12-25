plugins {
    id("composetemplate.android.library.compose")
}

android {
    namespace = "com.zoewave.probase.zoebrew.designsystem"
}

dependencies {
    implementation(project(":applications:zoebrew:model"))
    implementation(project(":core:ui"))
    implementation(project(":core:util"))
    implementation(libs.coil.compose)
    implementation(libs.zxing.core)
}
