plugins {
    id("composetemplate.android.library")
    id("composetemplate.kotlin.serialization")
}

android {
    namespace = "com.zoewave.probase.zoebrew.model"
}

dependencies {
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)
}
