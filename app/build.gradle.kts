import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// One fixed signing key so every new version installs over the old one and data is kept.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "app.pirannaal"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.pirannaal"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        // -Pvname=x.y.z overrides the name (used to test the update prompt)
        versionName = (project.findProperty("vname") as String?) ?: "1.6.1"
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("personal") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("personal")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("personal")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
        // The app speaks English and Malayalam: leave out the libraries' strings for every other language.
        localeFilters += listOf("en", "ml")
    }

    packaging {
        // Build metadata nothing reads at run time.
        resources.excludes += listOf("DebugProbesKt.bin", "META-INF/*.version", "kotlin-tooling-metadata.json")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.android)
    // Precompiles the app's hot paths on install so scrolling and animations are smooth from the first run.
    implementation(libs.androidx.profileinstaller)
    // Reads names and dates from screenshots of another birthday app, on the phone. The model lives in
    // Google Play services (fetched once on first use), so it adds little to the app itself.
    implementation(libs.play.services.mlkit.text.recognition)
    implementation(libs.play.services.base)

    testImplementation(libs.junit)
    // The phone's own JSON classes are empty stand-ins in laptop tests; this is the same API, for the backup tests.
    testImplementation(libs.json)
}
