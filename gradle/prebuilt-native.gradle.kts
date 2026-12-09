// Ready-made native libraries. Applied by the two modules that contain C++ code: engine/ and vision/.
//
// Compiling the C++ code needs the Android NDK and CMake and takes many minutes. So that the app can
// be built on any computer - also one without the NDK and without the internet - each of these
// modules keeps its compiled libraries in   <module>/prebuilt/lib/<CPU type>/   and a normal build
// simply packs them into the app.
//
// After changing C++ code, CMake files or anything under third_party/, compile again and refresh
// the prebuilt folders. On Windows run  tools/update-native-libs.bat : it unpacks the NDK and CMake
// that are stored in the project (toolchain/) and then runs
//
//     gradlew updatePrebuiltNative -Pbaduk.nativeFromSource=true
//
// (see docs/BUILDING.md, section 5).
//
// A normal build prints a warning when the C++ sources no longer match the prebuilt libraries.

import java.security.MessageDigest

val nativeFromSource = providers.gradleProperty("baduk.nativeFromSource").orNull == "true"
val builtAbis = providers.gradleProperty("baduk.abis").get().split(",").map { it.trim() }
val moduleName = project.name
val prebuiltLibs = layout.projectDirectory.dir("prebuilt/lib").asFile
val fingerprintFile = layout.projectDirectory.file("prebuilt/sources.sha256").asFile

/** The module's own native sources. (third_party/ is too big to watch: remember to rebuild after updating it.) */
val nativeSources = fileTree(projectDir) { include("CMakeLists.txt", "cmake/**", "src/main/cpp/**") }
val moduleDir = projectDir

/**
 * One checksum over all native sources. Line endings are ignored, so a copy made by Git still matches.
 * (It lives in an `object` so that the tasks below can use it without holding on to this script -
 * Gradle's configuration cache does not allow that.)
 */
object NativeSources {
    fun fingerprint(files: Iterable<File>, root: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        files.sortedBy { it.relativeTo(root).invariantSeparatorsPath }.forEach { file ->
            digest.update(file.relativeTo(root).invariantSeparatorsPath.toByteArray())
            digest.update(file.readBytes().filter { it != '\r'.code.toByte() }.toByteArray())
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

// Takes the freshly compiled libraries out of the module's own library file (.aar) and puts them into prebuilt/.
tasks.register<Sync>("updatePrebuiltNative") {
    group = "native"
    description = "Compiles the C++ code and stores the libraries in prebuilt/ (needs -Pbaduk.nativeFromSource=true)."
    val fromSource = nativeFromSource
    val abis = builtAbis
    val libs = prebuiltLibs
    val sources = nativeSources
    val root = moduleDir
    val stamp = fingerprintFile
    if (fromSource) dependsOn("bundleReleaseAar")
    from(zipTree(layout.buildDirectory.file("outputs/aar/$moduleName-release.aar"))) {
        include("jni/**/*.so")
        eachFile { path = path.removePrefix("jni/") }
        includeEmptyDirs = false
    }
    into(libs)
    doFirst {
        if (!fromSource) throw GradleException("updatePrebuiltNative compiles the C++ code: add  -Pbaduk.nativeFromSource=true")
        val missing = libs.listFiles().orEmpty().filter { it.isDirectory }.map { it.name } - abis.toSet()
        if (missing.isNotEmpty()) {
            throw GradleException("prebuilt/ holds libraries for $missing, which this build does not make. Run without -Pbaduk.abis.")
        }
    }
    doLast { stamp.writeText(NativeSources.fingerprint(sources.files, root) + "\n") }
}

// Warns when someone changed C++ code but the app would still be built with the old libraries.
if (!nativeFromSource) {
    val check = tasks.register("checkPrebuiltNative") {
        val sources = nativeSources
        val root = moduleDir
        val stamp = fingerprintFile
        val name = moduleName
        doLast {
            val recorded = if (stamp.isFile) stamp.readText().trim() else ""
            if (recorded != NativeSources.fingerprint(sources.files, root)) {
                logger.warn(
                    "\nWARNING: the C++ sources of :$name have changed, but the app is built with the older libraries in\n" +
                        "$name/prebuilt/. To use your changes run  tools/update-native-libs  (docs/BUILDING.md, section 5).\n",
                )
            }
        }
    }
    tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(check) }
}
