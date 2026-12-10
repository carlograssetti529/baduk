# How Baduk Lens is put together

## The four modules

```
            app            the screens (Kotlin, Jetpack Compose)
          /  |  \
     engine  |  vision     engine: KataGo + networks      vision: board from a photo
          \  |  /          (C++ and Kotlin)               (C++ with OpenCV, and Kotlin)
            core           plain Kotlin, no Android: board, rules, SGF, engine protocol, move facts
```

- `core` knows nothing about Android. Its tests run in a second.
- `engine` and `vision` each hide their C++ behind **one small Kotlin interface**
  (`AnalysisEngine`, `BoardRecognizer`). The app only sees those. Their other classes are in a
  package called `internal`.
- `app` has one folder per screen under `feature/`, shared drawing code under `ui/`, and saved
  data under `data/`.

## What happens when ...

**... a photo is scanned** (`app/feature/scan`, `vision`)

1. `ScanViewModel` gets a picture from the camera, the gallery or another app.
2. `BoardRecognizer.recognize` (vision) shrinks it and hands it to the C++ recogniser, which finds
   the grid and reads the stones.
3. `AnswerChecks` then checks that answer. If the grid was found, `GridGrow` makes sure it is the
   whole board (the recogniser sometimes sees only 13 x 13 lines of a 19 x 19 board), and
   `GridRepair` compares it with the dark lines of the picture and moves it onto them if it sits a
   line off somewhere. A grid the recogniser fitted and then gave up on is used only if the lines
   of the picture prove it (`GridProof`). Then `SecondLook` cuts the board out flat and reads the
   stones again with a certainty for every point. If that reading is doubtful (a washed-out photo
   of a screen, say), it also reads copies with repaired contrast, and `BestReading` picks the
   most believable one. Last, `LineCheck` takes away "white stones" that the grid lines show
   through.
   If no board was found and the picture has a plain margin - a white page, a frame - `PlainMargin`
   cuts the margin away and the search runs once more on the rest.
   `vision/README.md` describes every step with the numbers that were measured.
4. The result (`RecognitionResult.Found`: board, corners, doubtful points) becomes a
   `BoardReview`, which the review screen shows: grid over the photo, the board below, orange rings
   on doubtful points. The user corrects it and presses "Use this position".
5. The position goes into `GameStore`, which the analysis screen watches.

**... a position is analysed** (`app/feature/analysis`, `engine`, `core/analysis`)

1. `AnalysisViewModel` builds a `SearchKey` from the position, the settings and the engine state.
   A new key cancels the running search and starts the next one.
2. `PositionAnalyzer` turns the key into an `AnalysisRequest`; `KataGoRequestWriter` (core) writes
   it as one line of JSON; `EngineSession` (engine) sends it to KataGo through JNI.
3. KataGo answers twice a second with better and better results. `AnalysisResultReader` (core)
   turns each answer into an `AnalysisResult`.
4. `Candidates` makes the list of moves; `BoardMarks` decides what is drawn on the board.

**... a suggested move is tapped** (`app/feature/analysis/explain`, `core/insight`)

1. `AnalysisUiState.explanation` asks `ExplanationBuilder` for a `MoveExplanation`.
2. `TacticalReasons` says what the move does at once (captures, atari, saving, joining, cutting).
   These are facts from the rules (`core/insight/MoveFacts.kt`).
3. `OpponentFirst` makes a second search: the same stones, the opponent to move, the first move
   limited to the surroundings of the tapped move. `Comparison` sets the two forecasts side by side
   (`core/insight/OwnershipShift.kt`): which stones live or die, which points change hands, and how
   many points it is worth to get there first.
4. `RivalReasons` compares the move with the other suggestions.
5. `Pictures` lays out two board pictures (`ui/board/BoardDiagram.kt`); `ReasonText` turns every
   reason into a sentence; `ExplanationCard` shows it all.

## Where to change what

| I want to change ... | Look here |
|---|---|
| a text | `app/src/main/res/values/strings_*.xml`, Korean in `values-ko/` |
| a colour, the theme | `app/.../ui/theme/` (`Color.kt`, `BoardColors.kt`) |
| how the board, stones or marks are drawn | `app/.../ui/board/`, one file per layer (`StonesLayer.kt`, `SuggestionsLayer.kt`, ...) |
| what is drawn on the analysis board | `app/.../feature/analysis/BoardMarks.kt` |
| the list of suggested moves | `CandidateList.kt`, `CandidateMove.kt` |
| the explanation of a move: sentences | `explain/ReasonText.kt`, `strings_explain.xml` |
| ... which reasons are found | `explain/TacticalReasons.kt`, `explain/Comparison.kt`, `explain/RivalReasons.kt`, `core/.../insight/` |
| ... the pictures | `explain/Pictures.kt`, `explain/LocalArea.kt`, `ui/board/BoardWindow.kt`, `ui/board/BoardDiagram.kt` |
| what the engine is asked | `core/.../analysis/AnalysisRequest.kt`, `KataGoRequestWriter.kt` |
| what is read from the engine's answer | `core/.../analysis/AnalysisResult.kt`, `AnalysisResultReader.kt` |
| the engine's start settings (threads, memory) | `engine/.../internal/EngineConfigFile.kt` |
| the neural networks | `engine/README.md`, "Changing the neural network" |
| KataGo itself | `engine/third_party/KataGo` and `engine/cmake/katago_sources.cmake` |
| the scan screen | `app/.../feature/scan/` (`CaptureView.kt` = camera, `ReviewView.kt` = checking the result) |
| the order of the checks on the recogniser's answer | `vision/.../internal/AnswerChecks.kt`; the search itself, and the second search without the margin: `NativeBoardRecognizer.kt` |
| when a small grid is taken for a part of a bigger board | `vision/.../internal/GridGrow.kt` (the limits), `SeenLines.kt` (when a line counts as seen) |
| how a grid that sits beside the lines is repaired | `vision/.../internal/GridRepair.kt` (the limits), `GridSlide.kt`, `GridSearch.kt`, `LineFit.kt` |
| when a grid the recogniser gave up on is believed | `vision/.../internal/GridProof.kt` (the limits), `SeenLines.kt` |
| what counts as a plain margin, and where it is cut | `vision/.../internal/PlainMargin.kt` (the cut), `PaperCells.kt` (paper or not), `BusyBlock.kt` (which block is the board) |
| how doubtful photos are handled | `vision/.../internal/SecondLook.kt`, `ContrastRepair.kt`, `BestReading.kt`, `StoneReading.kt`; measurements in `vision/README.md` |
| which "white stones" are taken away again | `vision/.../internal/LineCheck.kt`, `GridLines.kt` |
| the recogniser itself (C++) | `vision/src/main/cpp/gobanrecog/` (copied from upstream; `SOURCE.txt` there lists the two local changes). Afterwards run `tools\update-native-libs.bat` |
| a setting: add or change | `app/.../data/AppSettings.kt`, `SettingsKeys.kt`, and a control in `feature/settings/` |
| the rules of Go (captures, ko) | `core/.../rules/GoRules.kt` |
| SGF reading and writing | `core/.../sgf/` |
| navigation between screens | `app/.../navigation/` |
| objects shared by all screens | `app/.../AppContainer.kt` |
| licence texts shown in the app | `app/src/main/assets/licenses/` (`index.json` lists them) |
| a version number | `gradle/libs.versions.toml`, then `offline/README.md` |
| the build tools (Java, Android SDK, NDK) | `toolchain/README.md` |
| what `build-apk.bat` does | `build-apk.bat`, `tools/use-bundled-tools.bat`, `tools/join-large-files.bat` |
| the logo | `branding/` |

## The shape of a screen

Every screen under `feature/` has the same parts:

| File | Job |
|---|---|
| `XxxScreen.kt` | Connects the view model to the navigation. A few lines. |
| `XxxViewModel.kt` | The logic. Produces one `XxxUiState`. |
| `XxxUiState.kt` | Everything the screen shows, as plain data. |
| `XxxActions.kt` | Everything the user can do, as a list of functions. |
| `XxxContent.kt` and smaller files | Drawing. They get the state and the actions, nothing else. |

Because drawing code only gets plain data, most logic can be tested without a phone.

## House rules

- **Small files.** One job per file; aim for under 150 lines, never much over 200. When a file
  grows, split it.
- **Say why.** Every file starts with a short comment that says what it is for, in plain words.
- **Numbers have names.** A limit like "at most 8 stones in a picture" is a named constant with a
  comment, next to the code that uses it.
- **Texts are not in code.** They are string resources, in English and Korean.
- **Nothing from the internet at run time.** No INTERNET permission, no downloads.
- **Nothing from the internet at build time** either: see `offline/README.md`.
- **Nothing installed.** The build tools are in `toolchain/`; scripts must not rely on anything
  outside the project folder.

## Tests

| Module | Command | What is tested |
|---|---|---|
| core | `gradlew :core:test` | rules, SGF, engine protocol (against recorded real answers), move facts |
| engine | `gradlew :engine:testReleaseUnitTest` | config file, network catalogue, query bookkeeping |
| vision | `gradlew :vision:testReleaseUnitTest` | reading the recogniser's answers, growing a grid and moving it onto the lines (also on real photos), the proof of a doubted grid, cutting a plain margin away, contrast repair, choosing a reading, the line check |
| app | `gradlew :app:testDebugUnitTest` | suggestions, explanations, board geometry and windows, grid projection |

`gradlew test` runs them all (on an empty Windows computer: `build-apk.bat test`). The C++ parts
and the screens themselves are tested by hand on a phone or an emulator.
