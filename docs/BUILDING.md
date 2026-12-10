# Building Baduk Lens

The project builds on a Windows computer that has **nothing installed and no internet**. Java, the
Android SDK, Gradle, every library, the AI engine with its neural networks, and even the C++
compiler are inside the project folder.

## 1. On an empty Windows computer

You need Windows 10 or 11 (64-bit) and free disk space: the folder takes 2.3 GB (4 GB with Git's
own data, the hidden folder `.git`), building adds about 3 GB, and compiling the C++ code
(section 5 - seldom needed) 4 GB more.

1. **Get the folder onto the computer.** On a computer with the internet, clone the Git
   repository (or use *Code > Download ZIP* on its web page). Copy the folder to the offline
   computer, for example on a USB stick, to a **short path without spaces**, such as `C:\baduk`.
   - If you downloaded a ZIP file: right-click it, choose *Properties*, tick *Unblock*, press OK,
     and only then unpack it. Otherwise Windows asks before running every script.
2. **Build.** Double-click `build-apk.bat`, or open a Command Prompt in the folder and run it:

   ```
   build-apk.bat
   ```

   The first build takes 5 to 15 minutes: it puts Gradle together, unpacks it, and compiles
   everything. Later builds take a minute or less. At the end the window says `Done` and where
   the app is - or `The build FAILED` - and, after a double-click, waits for a key.
3. **The app** is then at `app\build\outputs\apk\debug\app-debug.apk`.
4. **Put it on a phone.** Either copy the APK file to the phone and open it there (the phone asks
   whether to allow installing), or connect the phone by USB - with *USB debugging* switched on
   in its developer options - and run `install-apk.bat`.

| Command | Result |
|---|---|
| `build-apk.bat` | `app\build\outputs\apk\debug\app-debug.apk` - for trying things out |
| `build-apk.bat assembleRelease` | `app\build\outputs\apk\release\app-release.apk` - smaller and faster |
| `build-apk.bat test` | runs all unit tests |
| `build-apk.bat assembleRelease -Pbaduk.abis=arm64-v8a` | an APK for real phones only (smaller) |
| `build-apk.bat clean` | deletes what earlier builds made |
| `build-apk.bat --stop` | stops the background processes of the build (Gradle, the Kotlin compiler) - do this before you move or delete the folder |

Whatever you write after `build-apk.bat` is passed on to Gradle.

The APK holds code for two kinds of processors: `arm64-v8a` (real phones) and `x86_64` (emulators).

**What the script does.** It points the command window at the tools in `toolchain\` (nothing is
installed, and tools you may have installed yourself are left alone), puts the Gradle distribution
together from its two pieces, and runs `gradlew --offline`. What a build writes stays inside the
folder: `.gradle-home\` (Gradle's own files, about 1.5 GB) and the `build\` folders. Both can be
deleted at any time; the next build makes them again. Outside the folder the Android tools keep
only one small thing: the key that test builds are signed with, in `.android` in your user folder.

**Messages that are not errors:**

- `Downloading file:/C:/baduk/gradle/wrapper/gradle-9.4.1-bin.zip` - Gradle is unpacked from the
  project folder. Nothing comes from the internet.
- `Unable to strip the following libraries, packaging them as they are` - that step needs the C++
  tools, and it is not needed: the libraries in the project are stripped already.

## 2. What is in the folder

| What | Where |
|---|---|
| Java (JDK 21) | `toolchain/windows-x64/jdk` |
| Android SDK: platform 36.1, build-tools 36.0.0, platform-tools | `toolchain/windows-x64/android-sdk` |
| C++ tools: NDK 28.2.13676358, CMake 3.22.1 (packed) | `toolchain/windows-x64/cpp-tools` |
| Gradle 9.4.1 (in two pieces) | `gradle/wrapper/gradle-9.4.1-bin.zip.part01`, `.part02` |
| every Gradle plugin and library | `offline/maven/` |
| the C++ sources of KataGo, Eigen and OpenCV | `engine/third_party/`, `vision/third_party/` |
| the two neural networks | `engine/src/main/assets/katago/models/` |
| the compiled C++ libraries | `engine/prebuilt/`, `vision/prebuilt/` |

More about the tools: [toolchain/README.md](../toolchain/README.md). About the libraries:
[offline/README.md](../offline/README.md).

## 3. With Android Studio, or on Linux and macOS

The tools in `toolchain/` are for Windows. Everything else in the project works on any system,
also without the internet - you only have to bring your own tools:

| What | Version |
|---|---|
| A JDK | 17 or newer. Android Studio brings one (its folder `jbr`). |
| Android SDK Platform | 36.1 |
| Android SDK Build-Tools | 36.0.0 |
| NDK 28.2.13676358 and CMake 3.22.1 | only to change C++ code |

1. Tell the project where the Android SDK is: create the file `local.properties` in the project
   folder with one line (forward slashes, also on Windows). Android Studio writes this file by
   itself when you open the project.

   ```
   sdk.dir=/home/you/Android/Sdk
   ```
2. Make sure `JAVA_HOME` points to the JDK.
3. Run `./gradlew assembleDebug` (on Windows `gradlew assembleDebug`). On Linux and macOS first
   put the Gradle distribution together: `cat gradle/wrapper/gradle-9.4.1-bin.zip.part* > gradle/wrapper/gradle-9.4.1-bin.zip`

**Android Studio on Windows** can use the tools of the project: put
`sdk.dir=C:/baduk/toolchain/windows-x64/android-sdk` into `local.properties`, and choose
`toolchain\windows-x64\jdk` under *Settings > Build Tools > Gradle > Gradle JDK*. Run
`build-apk.bat` once before, so that the Gradle distribution is put together. Nothing needs to be
switched to "offline mode": the project itself only looks into `offline/maven`.

If a `local.properties` file exists, `build-apk.bat` uses the SDK named in it.

## 4. Changing Kotlin code, texts, pictures

Just build again; nothing else is needed. Texts are in `app/src/main/res/values/` (English),
`values-es/` (Spanish) and `values-ko/` (Korean): change a text in all three. `build-apk.bat test`
says which text or language is incomplete. [ARCHITECTURE.md](ARCHITECTURE.md) has a "where to
change what" table and a part about languages.

## 5. Changing C++ code (the AI engine, the board reader)

A normal build does **not** compile C++: it packs the ready-made libraries from `engine/prebuilt`
and `vision/prebuilt`. If you change a C++ file, the build prints a warning that the ready-made
library is older than the sources. Then run:

```
tools\update-native-libs.bat
```

It needs no internet. The first time it unpacks the compiler (the NDK) and CMake from
`toolchain\windows-x64\cpp-tools` - two or three minutes and 2.3 GB of disk space. Then it
compiles the engine and the board reader for both kinds of processors and stores the new
libraries in the two `prebuilt` folders. That takes 10 to 30 minutes. After that, build the app
as usual.

The new libraries are not the same files byte for byte as the old ones even when no source
changed (the compiler writes the folder's path into them), so Git shows them as changed.

While you work on C++ in Android Studio, set `baduk.nativeFromSource=true` in `gradle.properties`:
then every build compiles the C++ code and the debugger can step into it. Set it back afterwards
and run `tools\update-native-libs.bat`.

`BADUK_COMPILE_JOBS` (an environment variable) limits how many C++ files are compiled at the same
time. Set it to 2 or 3 on a computer with little memory: `set BADUK_COMPILE_JOBS=2`.

## 6. Changing a version number or adding a library

This is the one job that needs the internet, because the new files must be downloaded once:

1. Change `gradle/libs.versions.toml` (and the build files, for a new library).
2. On a computer with the internet run `tools\update-offline-repo.bat`. It downloads everything
   and brings `offline/maven` up to date. Details: [offline/README.md](../offline/README.md).
3. Copy the project folder to the offline computer again (or commit, push, and fetch it there).

Newer tools (JDK, Android SDK, NDK): [toolchain/README.md](../toolchain/README.md).

## 7. Trying the app on an emulator on another computer

`adb` can reach an emulator on another computer through a TCP tunnel. On the computer with the
emulator (the emulator listens on port 5555):

```
ssh -p 443 -R0:localhost:5555 tcp@a.pinggy.io
```

The tunnel prints an address such as `tcp://abcde-1-2-3-4.run.pinggy-free.link:12345`. On the
computer with the APK (`adb` is in `toolchain\windows-x64\android-sdk\platform-tools`):

```
adb connect abcde-1-2-3-4.run.pinggy-free.link:12345
adb -s abcde-1-2-3-4.run.pinggy-free.link:12345 install -r app/build/outputs/apk/debug/app-debug.apk
```

Such a tunnel is open to everyone who knows the address: close it (Ctrl+C) when you are done.

## 8. Before publishing

- The release build is signed with the debug key so that it installs at once. Create your own key
  and put it into `app/build.gradle.kts` (`signingConfigs`) before you give the app to others.
- Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
- `build-apk.bat bundleRelease` makes the `.aab` file that Google Play wants.

## 9. If something goes wrong

| Message or problem | Cause and cure |
|---|---|
| `ERROR: Java is missing` / `The Android SDK is missing` / `a piece of a large file is missing` | The folder was not copied completely. Copy it again; compare the number of files. |
| `could not be put together correctly (wrong size or checksum)` | A piece of the Gradle distribution was damaged while copying, or the disk is full. |
| Windows shows "Windows protected your PC" or asks before every script | The folder came from a downloaded ZIP that was not unblocked (section 1). Choose *More info > Run anyway*, or unblock the ZIP and unpack again. |
| The build fails with a path that is "too long", or with a strange "file not found" | Move the folder to a short path without spaces, such as `C:\baduk`. |
| `SDK location not found` | You are not using `build-apk.bat`, and `local.properties` is missing (section 3). |
| The SDK in `local.properties` is used instead of the one in the folder | Delete `local.properties`. |
| `Failed to find target with hash string 'android-36.1'` or `Build Tools revision 36.0.0` | Your own Android SDK lacks that part (section 3). The build never downloads it by itself. |
| `Could not resolve ...` / `Could not find ...:x.y.z` | A library is not in `offline/maven`. You changed a version or added a library: section 6. |
| `the C++ sources of :vision have changed, but the app is built with the older libraries` | Section 5. |
| `NDK not configured` / `CMake '3.22.1' was not found` | You asked for a C++ build without the C++ tools. Run `tools\unpack-cpp-tools.bat` (section 5). |
| The first build seems to hang for minutes | It is unpacking and compiling. An antivirus program that checks every new file makes this much slower. |
| `Timeout waiting to lock ...` or files "in use" | Another Gradle is running. `build-apk.bat --stop`, then try again. |
| `install-apk.bat` lists no device | Check the cable, switch on *USB debugging*, allow the computer on the phone. A computer without the internet may also lack the phone's USB driver: then copy the APK file to the phone and open it there. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, or the phone says "App not installed" | The app on the phone was built on another computer, and every computer signs test builds with its own key. Remove the app from the phone, then install again. |
| The app says "The engine could not start" | Open *Settings > About > Engine log* in the app; the last lines say why. |
