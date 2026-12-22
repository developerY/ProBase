plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.hilt")
    id("composetemplate.kotlin.serialization")
}

android {
    namespace = "com.zoewave.probase.gotmind.data"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(project(":applications:gotmind:model"))
    implementation(project(":applications:gotmind:database"))
    implementation(project(":core:data"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.squareup.retrofit)
    implementation(libs.retrofit.kotlinx.serialization.converter)
    implementation(libs.squareup.okhttp)
    implementation(libs.squareup.okhttp3.logging.interceptor)

    implementation(libs.tinkAndroid)
    implementation(variantOf(libs.zstdJni) { artifactType("aar") })

    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    ksp("androidx.hilt:hilt-compiler:${libs.versions.hiltWork.get()}")

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.squareup.mockwebserver)
    testImplementation(libs.truth)
    testImplementation(libs.zstdJni)
}
