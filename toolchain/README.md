# toolchain/ - the build tools, inside the project

A computer needs three things to build an Android app: Java, the Android SDK and (for C++ code) a
compiler. Normally they are installed from the internet. This project carries its own copies, so
it builds on a computer with **nothing installed and no internet**.

`build-apk.bat` and the scripts in `tools/` use these copies by themselves
(`tools/use-bundled-tools.bat` points them here). Nothing is installed on the computer, and tools
that are already installed are left alone.

The copies are for **Windows 10 or 11, 64-bit (x64)**. For Linux or macOS see
[docs/BUILDING.md](../docs/BUILDING.md), section 3.

## What is here

| Folder | What | Version | Size |
|---|---|---|---|
| `windows-x64/jdk` | Java: the JetBrains Runtime, the JDK that Android Studio brings | 21.0.10 | 93 MB |
| `windows-x64/android-sdk/platforms/android-36.1` | Android SDK Platform ("Android 16") - what the app is compiled against | 36.1 | 128 MB |
| `windows-x64/android-sdk/build-tools/36.0.0` | Android SDK Build-Tools - they pack and sign the APK | 36.0.0 | 137 MB |
| `windows-x64/android-sdk/platform-tools` | `adb` - installs the app on a phone | 37.0.0 | 11 MB |
| `windows-x64/cpp-tools/cpp-tools-01.zip` ... `-15.zip` | The C++ tools, packed: Android NDK and CMake | NDK 28.2.13676358, CMake 3.22.1 | 729 MB |

The first four are used as they are. The C++ tools are needed **only to compile the C++ code
yourself** - the AI engine (KataGo) and the board reader. A normal build packs the ready-made
libraries from `engine/prebuilt` and `vision/prebuilt` and never asks for them. When they are
needed, `tools/unpack-cpp-tools.bat` unpacks them to `windows-x64/android-sdk/ndk` and `.../cmake`
(2.3 GB, a few minutes); `tools/update-native-libs.bat` does that by itself.

They are stored as zip files because Git hosting sites refuse single files above 100 MB, and the
compiler has three of them. Each zip file can be unpacked alone; together they are the complete,
unchanged NDK and CMake folders of the Android SDK.

## Keep the Git repository private

Java (JetBrains Runtime) is free software - GPL version 2 with the Classpath Exception; the licence
texts are in `windows-x64/jdk/legal`. CMake has a BSD licence.

The Android SDK parts and the NDK come from Google under the *Android Software Development Kit
License Agreement* (https://developer.android.com/studio/terms). It lets you use them to develop
apps, but **not hand them on to others**. Carrying them to your own offline computer is using
them; putting them into a public repository would be handing them on. So keep the repository that
holds this folder private.

## Moving to newer versions

Do this on a computer with the internet and Android Studio (its *SDK Manager* downloads the parts):

1. **Android platform or build-tools:** copy the new folder from the installed SDK
   (`%LOCALAPPDATA%\Android\Sdk\platforms\android-XX`, `...\build-tools\X.Y.Z`) to the same place
   here, delete the old one, and change `compileSdk` / `buildToolsVersion` in the `build.gradle.kts`
   files.
2. **NDK or CMake:** install the new version with the SDK Manager, change `ndk` / `cmake` in
   `gradle/libs.versions.toml`, then pack it:

   ```
   powershell -ExecutionPolicy Bypass -File tools\pack-cpp-tools.ps1 -Ndk <version> -CMake <version>
   ```

   Delete `windows-x64/android-sdk/ndk`, `.../cmake` and `.../cpp-tools-unpacked.txt` if they are
   there, then compile the C++ code again with `tools\update-native-libs.bat`.
3. **Java:** replace `windows-x64/jdk` with another JDK for Windows x64, version 17 or newer
   (unpacked, so that `jdk\bin\java.exe` exists).
4. A new Android Gradle plugin usually wants new versions of all of these - and new libraries:
   see [offline/README.md](../offline/README.md).

Then test with the internet off: `build-apk.bat clean test assembleDebug`.
