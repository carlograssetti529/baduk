// Where Gradle gets its plugins and the app's libraries from.
//
// This project must build on a computer WITHOUT the internet. So the only source is the folder
// offline/maven inside this project. The internet is used only when you ask for it with
//     -Pbaduk.online=true
// which is needed once after changing a version number - see offline/README.md.
pluginManagement {
    val online = providers.gradleProperty("baduk.online").orNull == "true"
    repositories {
        if (online) {
            google {
                content {
                    includeGroupByRegex("com\\.android.*")
                    includeGroupByRegex("com\\.google.*")
                    includeGroupByRegex("androidx.*")
                }
            }
            mavenCentral()
            gradlePluginPortal()
        } else {
            maven {
                name = "offline"
                url = uri(rootDir.resolve("offline/maven"))
            }
        }
    }
}

dependencyResolutionManagement {
    val online = providers.gradleProperty("baduk.online").orNull == "true"
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (online) {
            google()
            mavenCentral()
        } else {
            maven {
                name = "offline"
                url = uri(rootDir.resolve("offline/maven"))
            }
        }
    }
}

rootProject.name = "BadukLens"

// One module per job. See docs/ARCHITECTURE.md for what lives where.
include(":core")   // pure Kotlin: board, rules of Go, SGF, the engine's text protocol
include(":engine") // KataGo (C++) + the Kotlin API that talks to it
include(":vision") // reading a board from a photo (C++ with OpenCV) + its Kotlin API
include(":app")    // the screens
