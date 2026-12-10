// The Android app: screens, navigation, settings. The heavy lifting is in :engine and :vision.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val nativeAbis: List<String> = providers.gradleProperty("baduk.abis").get().split(",").map { it.trim() }

android {
    namespace = "com.baduklens.app"
    compileSdk {
        version = release(36) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.baduklens.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += nativeAbis }
    }

    buildTypes {
        debug {
            // :engine and :vision have no debug build (their native code is always optimised),
            // so the debug app uses their release builds.
            matchingFallbacks += "release"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the debug key so the APK installs straight away.
            // Use your own key before publishing (see docs/BUILDING.md, "Before publishing").
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    androidResources {
        // Pack texts in the app's own languages only (docs/ARCHITECTURE.md, "Languages"). The libraries
        // bring theirs in some 80 languages; with those inside, a phone set to "French, then Spanish"
        // is told the app speaks French, and then shows the app's English texts instead of the Spanish.
        localeFilters += listOf("en", "es", "ko")

        // Assets whose names end in ".gz" would be stored as they are. Today there are none in the
        // finished app: the packaging unpacks the networks ("x.bin.gz" becomes "x.bin", see engine/README.md).
        noCompress += "gz"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":engine"))
    implementation(project(":vision"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// TranslationsTest reads the text files, the list of licences and this file as they are in the source folder,
// and CourseContentTest reads the course. Gradle has to know that, or it would not run the tests again after
// only a translation or a lesson changed.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main/assets/course").withPropertyName("course").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("src/main/res").withPropertyName("textFiles").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("src/main/assets/licenses/index.json").withPropertyName("licenceList").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("build.gradle.kts").withPropertyName("buildScript").withPathSensitivity(PathSensitivity.RELATIVE)
}
