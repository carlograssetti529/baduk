# offline/ - building without the internet

`offline/maven` is the project's own copy of every Gradle plugin and library it uses (about 850
files, 390 MB). `settings.gradle.kts` tells Gradle to look **only** here, so a build never needs - or
quietly uses - the internet.

The other things a build normally downloads are in the project as well:

| What | Where |
|---|---|
| Gradle itself | `gradle/wrapper/gradle-9.4.1-bin.zip` (named in `gradle-wrapper.properties`), stored in two pieces |
| Java, the Android SDK, the C++ tools (for Windows) | `toolchain/` - see `toolchain/README.md` |
| C++ sources of KataGo, Eigen, OpenCV | `engine/third_party/`, `vision/third_party/` |
| Neural networks | `engine/src/main/assets/katago/models/` |
| Compiled C++ libraries | `engine/prebuilt/`, `vision/prebuilt/` |

## When must this folder be refilled?

Only when you change a version in `gradle/libs.versions.toml`, add a library, or add a module.
Until you refill it, the build stops with "Could not find ...".

## How to refill it (needs the internet, once)

Run `tools/update-offline-repo.bat` (Windows; it uses the Java and Android SDK of the project) or
`tools/update-offline-repo.sh` (Linux, macOS; with your own JDK and SDK). It runs this command:

```
gradlew updateOfflineRepo -Pbaduk.online=true -g build/gradle-home-online --rerun-tasks
```

What the parts mean:

- `-Pbaduk.online=true` lets Gradle use Google's Maven repository, Maven Central and the Gradle
  plugin portal, for this one run.
- `-g build/gradle-home-online` gives Gradle an empty download folder, so that exactly what this
  project needs is downloaded, and nothing left over from other projects is copied.
- `--rerun-tasks` makes every task really run; a task that is skipped downloads nothing.
- `updateOfflineRepo` (defined in `gradle/offline-repo.gradle.kts`) builds and tests everything,
  then brings `offline/maven` in line with what was downloaded: new and changed files are written,
  files that are no longer used are removed, the rest is not touched. It also fetches the helper
  program `aapt2` for Windows, Linux and macOS, so the folder works on all three.

At the end the script stops the helper processes of this run and deletes the download folder. If
the run fails, `offline/maven` is left as it was or partly updated - never emptied; fix the cause
and run the script again.

Afterwards check that it worked, with the internet off:

```
build-apk.bat clean test assembleDebug assembleRelease
```

(`build-apk.bat` always runs Gradle with `--offline`. Without it: `gradlew --offline clean test ...`)

## A new module or a new kind of build?

Add its tasks to the list `everythingTheProjectBuilds` in `gradle/offline-repo.gradle.kts`.
Whatever those tasks need ends up in `offline/maven`.

## A new Gradle version

1. Download `gradle-<version>-bin.zip` from https://services.gradle.org/distributions/ and put it
   into `gradle/wrapper/`; delete the old zip and its pieces (`.part01`, `.part02`).
2. In `gradle/wrapper/gradle-wrapper.properties` change `distributionUrl` to the new file name and
   `distributionSha256Sum` to the checksum printed on the download page.
3. Git hosting sites refuse files above 100 MB, so the zip is stored in pieces. Change the file
   name in `tools/large-files.txt` (and in `.gitignore`, if the name no longer matches the rule
   there) and cut the new zip up:

   ```
   powershell -ExecutionPolicy Bypass -File tools\split-large-files.ps1
   ```

   `tools/join-large-files.bat` puts the pieces together again; `build-apk.bat` runs it before
   every build.
4. Refill `offline/maven` as described above.
