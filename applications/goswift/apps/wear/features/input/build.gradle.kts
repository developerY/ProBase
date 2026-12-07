plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.library.compose")
    id("composetemplate.android.hilt")
}

android {
    namespace = "com.zoewave.probase.goswift.wear.input"

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    implementation(project(":core:ui"))
    implementation(project(":core:util"))
    implementation(project(":applications:goswift:model"))
    implementation(project(":applications:goswift:data"))
    implementation(project(":applications:goswift:features:main"))
    
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.health.connect.client)
    implementation(libs.horologist.compose.layout)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
