import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// UI pieces that the editor app and the player app share: theme, keyboard focus, dialogs and tables.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kover)
    alias(libs.plugins.roborazzi)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "com.etologic.mahjongtournamentsuite.ui"
        // Compose 1.13 needs the Android 37.1 APIs (AAR metadata).
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        androidResources {
            enable = true
        }
    }

    jvm()

    iosArm64()
    iosSimulatorArm64()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        // The UI tests that run on the desktop and on the iOS simulator alike (docs/ios-release.md).
        jvmTest { kotlin.srcDir("src/uiTest/kotlin") }
        iosTest {
            kotlin.srcDir("src/uiTest/kotlin")
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.compose.ui.test)
            }
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.coil.compose)
            // The web apps tie the back stack of the navigation to the history of the browser.
            implementation(libs.androidx.navigation.compose)
            // The saved routes of a page refresh (RoutePersistence).
            implementation(libs.kotlinx.serialization.json)
            api(projects.designsystem)
            implementation(libs.koin.compose)
            implementation(libs.koin.core)
            implementation(projects.domain)
        }
        androidMain.dependencies {
            // The theme choice is stored with the Android platform context of the data module.
            implementation(projects.data)
            implementation(libs.androidx.activity.compose)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
        }
        jvmTest.dependencies {
            implementation(projects.screenshotTesting)
            implementation(libs.kotlin.test)
            implementation(libs.compose.ui.test.junit4.desktop)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// The UI tests look for English texts, so they run in English on every machine.
tasks.withType<Test>().configureEach {
    systemProperty("user.language", "en")
    systemProperty("user.country", "US")
    // Until the release no new check runs in CI: the analytics coverage runs only on a developer machine.
    if (System.getenv("CI") != null) filter { excludeTestsMatching("*AnalyticsCoverageTest") }
}
