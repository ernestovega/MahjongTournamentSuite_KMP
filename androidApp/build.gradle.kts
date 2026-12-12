import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Analytics needs the file google-services.json of the Android app. See docs/telemetry.md.
// Without the file the app builds and runs, and it sends no telemetry.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Release signing with the upload key of Google Play. The repository is public, so the keystore and its passwords are
// not in it: they come from `mts.signing.*` in local.properties, or from the variables MTS_SIGNING_*.
// Without them the release build is not signed. See docs/android-release.md.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.reader().use { load(it) }
}

fun signingValue(name: String): String? {
    val variable = "MTS_SIGNING_" + name.replace(Regex("([A-Z])"), "_$1").uppercase()
    return providers.environmentVariable(variable).orNull ?: localProperties.getProperty("mts.signing.$name")
}

android {
    namespace = "com.etologic.mahjongtournamentsuite"
    // Compose 1.13 needs the Android 37.1 APIs (AAR metadata).
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.etologic.mahjongtournamentsuite"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = libs.versions.admin.versionCode.get().toInt()
        versionName = libs.versions.admin.versionName.get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Every test runs in a new process with empty app data, so no session or cache leaks from one test to the next.
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    signingConfigs {
        val keystore = signingValue("storeFile")
        if (!keystore.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystore)
                storePassword = signingValue("storePassword")
                keyAlias = signingValue("keyAlias")
                keyPassword = signingValue("keyPassword")
            }
        }
    }

    buildTypes {
        getByName("release") {
            // R8 removes unused code and resources. The rules are in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        // The app of the staging Firebase project, for rehearsals: it installs next to the real app and never calls
        // the production backend. The project id is `mts.staging.project` in gradle.properties. See docs/staging.md.
        create("staging") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            matchingFallbacks += listOf("debug")
            val stagingProject = providers.gradleProperty("mts.staging.project").orNull.orEmpty()
            manifestPlaceholders["mtsBackendUrl"] =
                if (stagingProject.isBlank()) "" else "https://europe-southwest1-$stagingProject.cloudfunctions.net/api"
        }
    }

    // `-Pmts.testBuildType=staging` runs the instrumented tests (the automatic players of a rehearsal) on the
    // staging app.
    testBuildType = providers.gradleProperty("mts.testBuildType").orNull ?: "debug"

    // The end-to-end tests are the same ones as on iOS and the desktop (suite/src/e2eTest). This folder holds their
    // Android harness (src/androidTest: E2eSupport, E2eApi, JourneyApi) and the tests of rehearsals and scenarios.
    sourceSets["androidTest"].kotlin.directories += "../suite/src/e2eTest/kotlin"

    testOptions {
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        animationsDisabled = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    androidTestImplementation(projects.data)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestUtil(libs.androidx.test.orchestrator)
    androidTestImplementation(libs.androidx.test.ext.junit)
    // Older Espresso versions fail on the newest Android emulator images (InputManager.getInstance).
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.espresso.intents)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // kotlin.test.Test of the shared tests is org.junit.Test on Android.
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.kotlinx.datetime)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    "stagingImplementation"(libs.androidx.compose.ui.test.manifest)
    // The one Android app of the suite holds both applications. See SuiteRoot.
    implementation(projects.suite)
    implementation(projects.adminApp)
    implementation(projects.playerApp)
    implementation(projects.ui)
    implementation(projects.data)
    implementation(projects.domain)
    implementation(libs.androidx.activity.compose)
    debugImplementation(libs.compose.uiTooling)
    implementation(libs.compose.uiToolingPreview)
}
