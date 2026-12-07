plugins {
    id("composetemplate.android.library")
    id("composetemplate.android.room")

    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.gradle)
}

android {
    namespace = "com.seacatz.data"
    

    defaultConfig {
        
    }

    

    
}

dependencies {
    api(project(":applications:seacatz:core:domain"))
    api(project(":applications:seacatz:core:network"))
    api(project(":applications:seacatz:core:database"))

    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
}
