plugins {
    id("composetemplate.android.application")
    id("composetemplate.android.application.compose")
    id("composetemplate.android.hilt")
    id("composetemplate.kotlin.serialization")
}

android {
    namespace = "com.zoewave.probase.zoebrew"
    defaultConfig {
        applicationId = "com.zoewave.probase.zoebrew"
        versionCode = 1
        versionName = "0.1.0-alpha"
        buildConfigField("boolean", "DEMO_FIXTURES", "false")
        buildConfigField("boolean", "DEMO_USER_FIXTURES", "false")
        buildConfigField("boolean", "ALLOW_ALPHA_SEED_CATALOG", "true")
        buildConfigField("boolean", "ALLOW_OFFLINE_SIMULATED_ORDERING", "false")
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":applications:zoebrew:features:onboarding"))
    implementation(project(":applications:zoebrew:features:home"))
    implementation(project(":applications:zoebrew:features:locations"))
    implementation(project(":applications:zoebrew:features:menu"))
    implementation(project(":applications:zoebrew:features:cart"))
    implementation(project(":applications:zoebrew:features:orders"))
    implementation(project(":applications:zoebrew:features:rewards"))
    implementation(project(":applications:zoebrew:features:account"))

    implementation(project(":applications:zoebrew:designsystem"))
    implementation(project(":applications:zoebrew:data"))
    implementation(project(":applications:zoebrew:db"))
    implementation(project(":applications:zoebrew:model"))
    
    implementation(project(":core:ui"))

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.material3.adaptive.navigation3)

    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.junit)
    testImplementation(project(":applications:zoebrew:testing"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
}
