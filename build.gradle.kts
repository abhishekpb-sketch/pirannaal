plugins {
    alias(libs.plugins.android.application) apply false
    // Pins the Kotlin version used by AGP's built-in Kotlin support.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}

// Keep build outputs out of OneDrive (it would try to sync thousands of temp files).
val buildRoot = File(System.getProperty("user.home"), "AndroidBuilds/pirannaal")
allprojects {
    layout.buildDirectory.set(File(buildRoot, if (path == ":") "root" else name))
}
