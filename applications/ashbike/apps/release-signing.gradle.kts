/**
 * Release signing shared by the phone and watch apps.
 *
 * Set all four values in ~/.gradle/gradle.properties (never in this repository), or on CI as
 * ORG_GRADLE_PROJECT_<name> environment variables. Android Studio's "Generate Signed App Bundle"
 * wizard supplies its own key and also works.
 *
 * Without a key, packaging a release fails. To build one for local testing only, signed with the
 * debug key, pass -PashbikeLocalRelease=true. Google Play rejects bundles signed that way.
 */
val names = listOf("RELEASE_STORE_FILE", "RELEASE_STORE_PASSWORD", "RELEASE_KEY_ALIAS", "RELEASE_KEY_PASSWORD")
val credentials = names.mapNotNull { name ->
    providers.gradleProperty(name).orNull?.takeIf { it.isNotBlank() }?.let { name to it }
}.toMap()

val missing = names - credentials.keys
val signedByAndroidStudio = providers.gradleProperty("android.injected.signing.store.file").isPresent
val localRelease = credentials.isEmpty() &&
    providers.gradleProperty("ashbikeLocalRelease").orNull.toBoolean()

val storePath = credentials["RELEASE_STORE_FILE"]
val problem: String? = when {
    signedByAndroidStudio || localRelease -> null
    missing.isNotEmpty() ->
        "AshBike release signing is not set up. Missing: ${missing.joinToString()}.\n" +
            "Set them in ~/.gradle/gradle.properties, or use Android Studio's signed bundle wizard.\n" +
            "For a local test build only, pass -PashbikeLocalRelease=true."
    !file(storePath!!).isFile -> "RELEASE_STORE_FILE does not exist: ${file(storePath)}"
    else -> null
}

// Read by the build file that applies this script.
extra["releaseCredentials"] = credentials.takeIf { missing.isEmpty() }
extra["localRelease"] = localRelease

val checkReleaseSigning = tasks.register("checkReleaseSigning") {
    description = "Fails if a release would be packaged without the upload key."
    val message = problem
    val usesDebugKey = localRelease
    doLast {
        if (message != null) throw GradleException(message)
        if (usesDebugKey) logger.warn("w: LOCAL TEST BUILD: release signed with the debug key. Do not distribute.")
    }
}

// Lint, tests, and manifest tasks still run without a key.
tasks.configureEach {
    when (name) {
        "packageRelease", "packageReleaseBundle", "signReleaseBundle" -> dependsOn(checkReleaseSigning)
        // Fail before the long compile and R8 steps rather than after them.
        "preReleaseBuild" -> mustRunAfter(checkReleaseSigning)
    }
}
