// Reading a Go board from a photo: the recogniser (C++ with OpenCV) and the Kotlin API around it.
//
// A normal build does NOT compile the C++ code: it packs the ready-made libraries from prebuilt/lib,
// so no NDK is needed. To compile it yourself (needs the NDK and CMake) build with
//     -Pbaduk.nativeFromSource=true
// When and how to refresh prebuilt/: see gradle/prebuilt-native.gradle.kts.
plugins {
    alias(libs.plugins.android.library)
}

val nativeAbis: List<String> = providers.gradleProperty("baduk.abis").get().split(",").map { it.trim() }
val nativeFromSource: Boolean = providers.gradleProperty("baduk.nativeFromSource").orNull == "true"

android {
    namespace = "com.baduklens.vision"
    compileSdk {
        version = release(36) { minorApiLevel = 1 }
    }
    // This module has no debug build (see the end of this file), so its unit tests run on the release build.
    testBuildType = "release"

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        ndk { abiFilters += nativeAbis }
        consumerProguardFiles("consumer-rules.pro")
    }

    if (nativeFromSource) {
        // Compile the C++ code with CMake (CMakeLists.txt in this folder).
        ndkVersion = libs.versions.ndk.get()
        defaultConfig {
            externalNativeBuild {
                cmake { arguments += "-DANDROID_STL=c++_static" }
            }
        }
        externalNativeBuild {
            cmake {
                path = file("CMakeLists.txt")
                version = libs.versions.cmake.get()
            }
        }
    } else {
        // Pack the ready-made libraries.
        sourceSets {
            getByName("main") { jniLibs.directories.add("prebuilt/lib") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// The native code is always fully optimised (an unoptimised engine is about ten times slower), so a
// separate "debug" build of this module would add nothing. The app's debug build uses this module's
// release build instead (see `matchingFallbacks` in app/build.gradle.kts).
androidComponents {
    beforeVariants(selector().withBuildType("debug")) { it.enable = false }
}

dependencies {
    api(project(":core"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.serialization.json)   // reads the stone reader's JSON answer (internal/StoneReadingText.kt)

    testImplementation(libs.junit)
}

// The tasks updatePrebuiltNative and checkPrebuiltNative.
apply(from = rootProject.file("gradle/prebuilt-native.gradle.kts"))
