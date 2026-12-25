plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.hilt")
    id("composetemplate.android.room")
    id("composetemplate.kotlin.serialization")
}

android {
    namespace = "com.zoewave.probase.zoebrew.db"
}

dependencies {
    implementation(project(":applications:zoebrew:model"))
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
}
