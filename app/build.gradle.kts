import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use(::load)
    }
}

val releaseStoreFile = providers.gradleProperty("SCANLY_RELEASE_STORE_FILE")
    .orElse(providers.environmentVariable("SCANLY_RELEASE_STORE_FILE"))
    .orElse(localProperties.getProperty("SCANLY_RELEASE_STORE_FILE") ?: "")
    .get()
    .trim()

val releaseStorePassword = providers.gradleProperty("SCANLY_RELEASE_STORE_PASSWORD")
    .orElse(providers.environmentVariable("SCANLY_RELEASE_STORE_PASSWORD"))
    .orElse(localProperties.getProperty("SCANLY_RELEASE_STORE_PASSWORD") ?: "")
    .get()
    .trim()

val releaseKeyAlias = providers.gradleProperty("SCANLY_RELEASE_KEY_ALIAS")
    .orElse(providers.environmentVariable("SCANLY_RELEASE_KEY_ALIAS"))
    .orElse(localProperties.getProperty("SCANLY_RELEASE_KEY_ALIAS") ?: "")
    .get()
    .trim()

val releaseKeyPassword = providers.gradleProperty("SCANLY_RELEASE_KEY_PASSWORD")
    .orElse(providers.environmentVariable("SCANLY_RELEASE_KEY_PASSWORD"))
    .orElse(localProperties.getProperty("SCANLY_RELEASE_KEY_PASSWORD") ?: "")
    .get()
    .trim()

val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all(String::isNotBlank)

// Slim OpenCV 5.0.0 (only the modules the app uses), built by scripts/opencv/build_slim_opencv.py.
// Without it the build falls back to the full Maven artifact: same API and results, ~32 MB more
// native code. Release builds refuse the fallback so a release never ships the full library;
// -Pscanly.allowFullOpenCv=true allows it on purpose (A/B comparisons against the official AAR).
val slimOpenCvAar = rootProject.file("third_party/opencv/opencv-5.0.0-slim.aar")
val allowFullOpenCv = providers.gradleProperty("scanly.allowFullOpenCv").orNull == "true"
val buildingRelease = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
if (buildingRelease && !slimOpenCvAar.exists() && !allowFullOpenCv) {
    throw GradleException(
        "Release builds need ${slimOpenCvAar.relativeTo(rootDir)}; build it with " +
            "scripts/opencv/build_slim_opencv.py (see docs/development/opencv.md).",
    )
}

android {
    namespace = "in.c1ph3rj.scanly"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "in.c1ph3rj.scanly"
        minSdk = 29
        targetSdk = 36
        versionCode = 26
        versionName = "1.0.26"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            buildConfigField("String", "UPDATE_CHANNEL", "\"github\"")
            // x86_64 emulators: without native x86_64 libraries LiteRT runs under ARM translation
            // (Berberis) and segfaults on its first inference (e.g. the automatic model benchmark
            // when Settings opens). Debug only, so release APK sizes are unchanged.
            ndk {
                abiFilters += "x86_64"
            }
        }

        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        create("githubRelease") {
            initWith(getByName("release"))
            buildConfigField("String", "UPDATE_CHANNEL", "\"github\"")
            matchingFallbacks += listOf("release")
        }

        create("playStoreRelease") {
            initWith(getByName("release"))
            buildConfigField("String", "UPDATE_CHANNEL", "\"playStore\"")
            matchingFallbacks += listOf("release")
        }

        // What :baselineprofile installs and drives: the GitHub release build, optimised by R8
        // like a real release but with readable names (a baseline profile lists classes and
        // methods by name), measurable from adb, debug-signed, and runnable on x86_64 emulators.
        // Never distributed. See baselineprofile/README.md.
        create("benchmark") {
            initWith(getByName("githubRelease"))
            signingConfig = signingConfigs.getByName("debug")
            isProfileable = true
            proguardFiles("benchmark-rules.pro")
            matchingFallbacks += listOf("release")
            ndk {
                abiFilters += "x86_64"
            }
        }
    }
    sourceSets {
        // Same update bindings as the GitHub release it mirrors.
        getByName("benchmark") {
            java.srcDir("src/githubRelease/java")
            kotlin.srcDir("src/githubRelease/java")
        }
        // Synthetic photos drawn the same way for JVM and device tests.
        for (tests in listOf("test", "androidTest")) {
            getByName(tests) { kotlin.srcDir("src/sharedTest/java") }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    androidResources {
        noCompress += "tflite"
    }
    packaging {
        resources {
            // PDFBox pulls in all of BouncyCastle. These are lookup tables for its post-quantum
            // Picnic and SIKE algorithms, which PDF encryption never uses (about 4 MB in the APK).
            excludes += listOf(
                "org/bouncycastle/pqc/crypto/picnic/*.properties",
                "org/bouncycastle/pqc/crypto/sike/*.properties",
            )
        }
    }
    bundle {
        language {
            // Welcome and Settings must be able to switch to any supported language offline.
            enableSplit = false
        }
    }
    // Tiny JNI helper (CPU affinity) that keeps LiteRT inference bit-reproducible; see CpuAffinity.kt.
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    testOptions {
        animationsDisabled = true
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
    }
}

androidComponents {
    beforeVariants { variant ->
        if (variant.buildType == "release") {
            variant.enable = false
        }
    }

    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        tasks.matching { it.name == "ksp${variantName}Kotlin" }.configureEach {
            doFirst {
                mkdir(layout.buildDirectory.dir("generated/ksp/${variant.name}"))
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.exifinterface)
    if (slimOpenCvAar.exists()) {
        // Debug uses the full Maven AAR (same API and results) because the slim AAR is ARM-only
        // and debug builds also target x86_64 emulators; release variants ship the slim one.
        debugImplementation(libs.opencv)
        // Full AAR here too: the slim one has no x86_64 libraries for emulators.
        "benchmarkImplementation"(libs.opencv)
        releaseImplementation(files(slimOpenCvAar))
        "githubReleaseImplementation"(files(slimOpenCvAar))
        "playStoreReleaseImplementation"(files(slimOpenCvAar))
    } else {
        implementation(libs.opencv)
    }
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.google.ai.edge.litert)
    implementation(libs.google.dagger.hilt.android)
    implementation(libs.google.play.app.update)
    implementation(libs.google.play.app.update.ktx)
    implementation(libs.google.play.review)
    implementation(libs.google.play.review.ktx)
    implementation(libs.pdfbox.android)
    implementation(libs.mlkit.barcode.scanning)
    // Unbundled: Google Play services downloads the model, and play-services-base asks it to.
    implementation(libs.mlkit.text.recognition)
    implementation(libs.play.services.base)
    implementation(libs.zxing.core)
    implementation(libs.androidx.webkit)
    // Applies the bundled baseline profile on installs that do not come from Play (GitHub APKs).
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.room.compiler)
    ksp(libs.google.dagger.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)
    testImplementation(libs.junit)
    // Real org.json for JVM tests; android.jar only ships stubs.
    testImplementation(libs.org.json)
    // ICU4J has the same Transliterator as android.icu, so romanization quality is testable on the JVM.
    testImplementation(libs.icu4j)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.uiautomator)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestUtil(libs.androidx.test.orchestrator)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
