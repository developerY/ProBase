plugins {
    id("composetemplate.android.library")
}

android {
    namespace = "com.zoewave.probase.zoebrew.testing"
}

dependencies {
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
