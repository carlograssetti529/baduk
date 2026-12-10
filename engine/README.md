# engine - the Go engine inside the app

This module is [KataGo](https://github.com/lightvector/KataGo) v1.18.2 (C++), built for Android
with its CPU back end (Eigen), plus a small Kotlin layer. It runs entirely on the phone.

## How the app uses it

```kotlin
val engine = AnalysisEngines.create(context)          // one for the whole app
engine.start(engine.models.first())                    // loads a network; engine.state tells how far it is
engine.analyze(AnalysisRequest(position)).collect { result -> ... }   // better and better results
```

`AnalysisEngine.kt` is the whole public surface. Everything in `internal/` is private to the module.

## What is where

| Path | What |
|---|---|
| `src/main/kotlin/.../AnalysisEngine.kt` | The interface the app uses. |
| `src/main/kotlin/.../EngineState.kt`, `EngineFailure.kt` | What the engine is doing, and the kinds of failure. The engine only names the kind and adds KataGo's technical words; the sentence in the user's language is the app's (`app/.../ui/text/EngineFailureText.kt`). |
| `src/main/kotlin/.../internal/KataGoEngine.kt` | Starting, stopping, state; starting again when a search needs another board size. |
| `.../internal/BoardFit.kt` | The board sizes KataGo is started for, and the rule for changing (see "Board sizes" below). |
| `.../internal/EngineSession.kt`, `QueryRegistry.kt` | One run of the engine; which answer belongs to which question. |
| `.../internal/EngineConfigFile.kt` | The settings KataGo is started with (threads, memory, board size). |
| `.../internal/NativeEngine.kt`, `KataGoNative.kt` | The doorway to the C++ side. The tests put a scripted engine behind the same doorway (`src/test/.../FakeNative.kt`). |
| `.../internal/ModelCatalog.kt`, `ModelInstaller.kt` | The list of networks; copying one out of the APK on first use. |
| `src/main/cpp/` | The bridge between Kotlin and KataGo: KataGo's analysis engine runs in a thread and "talks" through two queues of text lines instead of a console. |
| `src/main/assets/katago/models.json`, `models/` | The neural networks. |
| `third_party/KataGo`, `third_party/eigen` | Sources, unchanged. |
| `cmake/` | Which KataGo files are compiled, and with which options. |
| `prebuilt/lib/<processor>/libkatago_jni.so` | The compiled library that a normal build packs. |

The text protocol itself (what is asked, what is answered) is in the `core` module:
`core/src/main/kotlin/com/baduklens/core/analysis/`.

## Board sizes

KataGo lays its network out for one board size when it starts (`maxBoardSizeForNNBuffer` in its
config file). Two facts follow, and `BoardFit.kt` is built on them:

- A **smaller** board works, but every search costs what the large board costs. Measured on an
  emulator with the 18-block network: a short 9-line game needed 55 s of searching on an engine
  started for 19 lines and 21 s on one started for 9; a 13-line game 55 s and 38 s.
- A **larger** board does not work: KataGo throws an error in a search thread and the whole app
  ends. `EngineSession.analyze` therefore refuses such a search before it reaches KataGo.

So the engine is started for 9, 13 or 19 lines - the smallest of these that holds the board - and
`KataGoEngine.sessionFor` starts it again when a search comes for a board that needs another size.
That takes about one second with the 10-block network and about two with the 18-block one (on an
emulator); the state stays `Ready` and the search simply waits. The rules:

- a larger board always changes the engine; a search that was running is asked again on the new one;
- a smaller board changes it only while no other search is running;
- the next start of the app is made for the board of the last start (it is read back from
  `analysis.cfg`), the very first one for 19 lines.

To add a size, add it to `BoardFit.SIZES` and try it on a phone.

## Changing the neural network

The networks are ordinary KataGo network files from https://katagotraining.org/networks/ .

1. Put the file into `src/main/assets/katago/models/`.
2. Add an entry to `src/main/assets/katago/models.json`:
   - `id` - a short name; the user's choice is saved under it
   - `title`, `summary` - shown in the settings if the app has no translated text for the `id`
     (translations: `app/.../feature/settings/ModelNames.kt`)
   - `file` - the file name
   - `bytes` - the file's size
   - `recommendedVisits` - a sensible number of playouts on a phone (bigger networks: fewer)
   - `url`, `sha256` - where the file came from and its checksum, for your own records
3. The first entry is the default network.

A bigger network is stronger per playout but slower: on a phone's CPU the 18-block network manages
only a few playouts per second, the 10-block network several times more. The APK grows by the
size of the file.

Good to know: Android's packaging unpacks every asset whose name ends in `.gz`. Inside the APK the
network `x.bin.gz` is therefore `x.bin`. KataGo reads both, and `ModelCatalog` knows about it.

## Changing the C++ code

A normal build packs `prebuilt/lib`. After changing C++ code (here or in `third_party`), compile
and store new libraries - `docs/BUILDING.md`, section 5:

```
tools\update-native-libs.bat
```

It needs no internet: the compiler (NDK) and CMake are in the project (`toolchain/`). On Linux and
macOS, with your own NDK: `gradlew updatePrebuiltNative -Pbaduk.nativeFromSource=true`.

`prebuilt/sources.sha256` is a checksum of the C++ sources the libraries were built from. The build
compares it with the sources and warns when they differ.
