// Keeps the folder offline/maven complete, so the project builds without the internet.
// Applied by the top-level build.gradle.kts. How to use it: offline/README.md.
//
//   gradlew updateOfflineRepo -Pbaduk.online=true -g build/gradle-home-online --rerun-tasks
//
// (tools/update-offline-repo.bat and .sh run exactly this command.)
//
// How it works. Gradle keeps what it downloads in its own cache, one folder per file:
//     <gradle home>/caches/modules-2/files-2.1/<group>/<name>/<version>/<checksum>/<file>
// A Maven repository holds the same files as
//     offline/maven/<group, with / instead of .>/<name>/<version>/<file>
// The task first runs every build task of the project (so that everything gets downloaded),
// then brings offline/maven in line with the cache: it writes the files that are new or different
// and removes the ones that are no longer used. Files that are already right are not touched -
// on Windows a Gradle that is still running keeps them open, and they could not be replaced.
//
// One trap: Gradle keeps some files under a different name than the repository uses. A library's
// metadata (its ".module" file) lists both - "name" is the name in Gradle's cache, "url" the name
// in the repository, for example
//     "name": "navigation-runtime-release.aar",  "url": "navigation-runtime-android-2.9.8.aar"
// So each file gets its repository name ([repositoryNames] below).

import groovy.json.JsonSlurper

/**
 * Every task whose plugins and libraries must be in offline/maven: "build" compiles, tests and
 * checks (lint) all variants of a module. Add the tasks of new modules here.
 */
val everythingTheProjectBuilds = listOf(
    ":core:build",
    ":engine:build",
    ":vision:build",
    ":app:build",
    ":app:bundleRelease",
)

val online = providers.gradleProperty("baduk.online").orNull == "true"
val downloads = gradle.gradleUserHomeDir.resolve("caches/modules-2/files-2.1")
val offlineRepo = rootDir.resolve("offline/maven")

tasks.register("updateOfflineRepo") {
    group = "offline"
    description = "Downloads every plugin and library of the project and copies them into offline/maven."
    notCompatibleWithConfigurationCache("Reads Gradle's own download cache.")
    dependsOn(everythingTheProjectBuilds)

    doLast {
        check(downloads.isDirectory) { "Gradle's download cache was not found at $downloads" }
        fetchAapt2ForOtherSystems()
        val wanted = HashSet<File>()
        var written = 0
        // The five folder levels of Gradle's cache: group / name / version / checksum / file.
        for (group in downloads.folders()) for (name in group.folders()) for (version in name.folders()) {
            val target = offlineRepo.resolve("${group.name.replace('.', '/')}/${name.name}/${version.name}")
            val files = version.folders().flatMap { it.listFiles().orEmpty().toList() }
            val repositoryName = repositoryNames(files)
            for (file in files) {
                // normalize(): a few libraries point into a neighbouring folder ("../33.3.1-android/guava-...jar").
                val place = target.resolve(repositoryName[file.name] ?: file.name).normalize()
                wanted += place
                if (!place.isFile || !file.hasSameContentAs(place)) {
                    file.copyTo(place, overwrite = true)
                    written++
                }
            }
        }
        val unused = offlineRepo.walkBottomUp().filter { it.isFile && it !in wanted }.toList()
        val stuck = unused.filterNot { it.delete() }
        offlineRepo.walkBottomUp().filter { it.isDirectory }.forEach { it.delete() } // only empty folders go
        println("offline/maven now holds ${wanted.size} files: $written written, ${unused.size - stuck.size} unused ones removed.")
        check(stuck.isEmpty()) {
            "${stuck.size} unused files could not be removed, for example ${stuck.first()}. " +
                "Another Gradle is probably still using them: run  gradlew --stop,  close Android Studio, and run this again."
        }
    }
}

// The copy is only complete if every task really ran. Stop early, with a clear message, if it would not be.
gradle.taskGraph.whenReady {
    if (hasTask(":updateOfflineRepo")) {
        if (!online) throw GradleException("updateOfflineRepo needs the internet: add  -Pbaduk.online=true")
        if (!gradle.startParameter.isRerunTasks) {
            throw GradleException("updateOfflineRepo must run every task again: add  --rerun-tasks  (or use tools/update-offline-repo)")
        }
    }
}

fun File.folders(): List<File> = listFiles().orEmpty().filter { it.isDirectory }

fun File.hasSameContentAs(other: File): Boolean =
    length() == other.length() && java.nio.file.Files.mismatch(toPath(), other.toPath()) == -1L

/**
 * For the [files] of one version of one library: name in Gradle's cache -> name in the repository,
 * read from the library's ".module" file. Empty if it has none, or if all names are the same.
 */
fun repositoryNames(files: List<File>): Map<String, String> {
    val metadata = files.firstOrNull { it.name.endsWith(".module") } ?: return emptyMap()
    val variants = (JsonSlurper().parse(metadata) as Map<*, *>)["variants"] as? List<*> ?: return emptyMap()
    return variants
        .flatMap { variant -> (variant as Map<*, *>)["files"] as? List<*> ?: emptyList<Any?>() }
        .associate { entry -> (entry as Map<*, *>).let { it["name"] as String to it["url"] as String } }
}

/**
 * The Android plugin uses a helper program, "aapt2", that is different for Windows, Linux and macOS,
 * and Gradle only downloads the one for the computer it runs on. This fetches the other two as well,
 * so offline/maven works on every system.
 */
fun fetchAapt2ForOtherSystems() {
    val version = downloads.resolve("com.android.tools.build/aapt2").folders().maxByOrNull { it.lastModified() }?.name
        ?: return // this project did not use aapt2 - nothing to add
    val allSystems = listOf("windows", "linux", "osx").map { dependencies.create("com.android.tools.build:aapt2:$version:$it@jar") }
    configurations.detachedConfiguration(*allSystems.toTypedArray()).resolve()
}
