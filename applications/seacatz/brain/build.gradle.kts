plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":applications:seacatz:core:domain"))
    api(project(":applications:seacatz:intelligence:wind"))
    api(project(":applications:seacatz:intelligence:wave"))
    api(project(":applications:seacatz:intelligence:tidal"))
    api(project(":applications:seacatz:intelligence:water"))
    api(project(":applications:seacatz:intelligence:marine"))
    api(project(":applications:seacatz:intelligence:weather"))
    api(project(":applications:seacatz:intelligence:forecast"))

    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
