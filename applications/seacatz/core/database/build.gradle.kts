plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.room")
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.seacatz.core.database"
}

dependencies {
    api(project(":applications:seacatz:core:domain"))
}
