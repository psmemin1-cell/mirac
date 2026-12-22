plugins {
    alias(libs.plugins.android.application)
}

// The watch companion. It shares the phone app's applicationId and signing key, which the
// Wearable Data Layer requires; the phone pushes the coming week's times, the watch only shows them.
android {
    namespace = "com.mirac.namazvakti.wear"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.mirac.namazvakti"
        // Wear OS 3 (Galaxy Watch4) and newer.
        minSdk = 30
        targetSdk = 36
        versionCode = 9
        versionName = "1.7.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = false
    }

    androidResources {
        localeFilters += listOf("tr", "en")
    }

    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }

    lint {
        abortOnError = true
        checkDependencies = false
        // ObsoleteSdkInt: the adaptive icon is shared verbatim with the phone app (minSdk 26).
        disable += listOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "ObsoleteSdkInt")
    }
}

dependencies {
    implementation(libs.play.services.wearable)
    implementation(libs.wear.tiles)
    implementation(libs.wear.protolayout)
    implementation(libs.wear.protolayout.expression)
    implementation(libs.wear.complications.source)
    implementation(libs.concurrent.futures)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
