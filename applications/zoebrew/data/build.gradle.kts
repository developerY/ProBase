plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.hilt")
    id("composetemplate.kotlin.serialization")
    id("composetemplate.test")
}

android {
    namespace = "com.zoewave.probase.zoebrew.data"

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":applications:zoebrew:model"))
    implementation(project(":applications:zoebrew:db"))
    implementation(project(":core:data"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.squareup.retrofit)
    implementation(libs.retrofit.kotlinx.serialization.converter)
    implementation(libs.squareup.okhttp)
    implementation(libs.squareup.okhttp3.logging.interceptor)

    implementation(libs.tinkAndroid)
    implementation(variantOf(libs.zstdJni) { artifactType("aar") })

    testImplementation(libs.squareup.mockwebserver)
    testImplementation(libs.zstdJni)
}
