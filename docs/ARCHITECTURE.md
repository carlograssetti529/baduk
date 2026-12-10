# How Baduk Lens is put together

## The four modules

```
            app            the screens (Kotlin, Jetpack Compose)
          /  |  \
     engine  |  vision     engine: KataGo + networks      vision: board from a photo
          \  |  /          (C++ and Kotlin)               (C++ with OpenCV, and Kotlin)
            core           plain Kotlin, no Android: board, rules, SGF, engine protocol, move facts,
                           the learning course (reading lessons, judging answers), the rules of
                           the daily training (repetition, daily goal, days in a row), and the
                           teaching game (setup, how the teacher chooses a move, the review)
```

- `core` knows nothing about Android. Its tests run in a second.
- `engine` and `vision` each hide their C++ behind **one small Kotlin interface**
  (`AnalysisEngine`, `BoardRecognizer`). The app only sees those. Their other classes are in a
  package called `internal`.
- `app` has one folder per screen under `feature/`, shared drawing code under `ui/`, and saved
  data under `data/`.

## The screens

```
home ─┬─> lesson                 the next lesson, step by step
      ├─> training               the daily training: finished exercises, asked again
      ├─> play ─┬─> analysis     a teaching game against the engine; "See why" studies a mistake
      │         └─> training     the mistakes of the game are exercises of the training
      ├─> learn ─┬─> lesson      the lessons of a level
      │          └─> exam        the exam at the end of the level
      ├─> exam                   the level test: "which level fits me?"
      ├─> scan ──> analysis      a board from a photo, then the engine's advice
      ├─> analysis ──> scan      the board set up by hand; the camera is one tap away
      └─> settings ──> about
```

`app/.../navigation/` holds this map: `Routes.kt` names the screens, `AppNavigation.kt` says which
button leads where.

## What happens when ...

**... a lesson is taken** (`app/feature/lesson`, `app/data/course`, `core/course`)

1. The lessons are text files in `app/src/main/assets/course/`: boards and answers once, the
   words once per language. `CourseRepository` reads them through `CourseLibrary` (core).
   [COURSE.md](COURSE.md) describes the files.
2. `LessonViewModel` loads the lesson and keeps a `LessonSession`: the step on the screen and how
   far the learner is with it. Every tap goes to the session, which answers with the next state.
   In a problem `PlayProgress` (core) plays the learner's stone by the rules of Go, looks it up
   in the lesson's answers and plays the lesson's reply.
3. `LessonUi` turns the session and the lesson's words into a `LessonUiState`; `LessonBoards`
   decides what is drawn on the board. The board is the same `GoBoardView` as everywhere else.
4. After the last step `ProgressRepository` stores the lesson as done (a DataStore file of its
   own, "course"). `CoursePath` works out from that which lesson comes next; the home screen
   and the list of lessons show it.

**... an exam is sat** (`app/feature/exam`, `app/data/course`, `core/course`)

1. An exam is text files too: `assets/course/exams/<exam>.exam` holds the questions, written like
   the steps of a lesson, and `<language>/exams/<exam>.txt` their words ([COURSE.md](COURSE.md),
   "Exams"). `ExamPapers` turns the exam's id into an `ExamPaper`: which questions there are, how
   many a sitting asks and what passes. For the id `level-test` it builds a paper from the exams
   of all levels.
2. "Start" makes an `ExamSession` from the paper and a random seed: the questions of this
   sitting, in their order. The seed is kept in the screen's saved state, so a sitting the system
   interrupts goes on with the same questions (`ExamPaper.resume`).
3. Every tap goes to the session. A question has one try; the session notes right or wrong, and
   `ExamUi` shows the solution with the exam's explanation. A question is drawn by the parts of
   the lesson screen (`StepLayouts.kt`), because it *is* a step.
4. After the last question `ExamOutcomes` works out the result: the score, passed or not, and the
   lessons of the wrong answers. `ProgressRepository.saveExam` keeps the best sitting. The level
   test stores nothing; it names a level, and "Start at this level" makes that the learner's level.

**... the daily training is done** (`app/feature/training`, `app/data/training`, `core/training`)

1. The training has no exercises of its own. `TrainingDeck` collects what it can ask: the
   mistakes of the learner's own teaching games first (`OwnGameDrill` makes an exercise of each:
   "find the better move", one try), then the exercises of the lessons the learner has finished,
   and the exam questions about those lessons (their `from` line). Every one has a name
   (`DrillKeys`): `game:<game>-<move>`, `<lesson>/<step>` or `<exam>#<question>`.
2. Under that name `TrainingRepository` remembers a `Review` (core): a box from 1 to 5 and the day
   the exercise is due again (a DataStore file of its own, "training"). `DrillPicker` (core) picks
   the ten exercises of a session: what is due first, three places for exercises never asked,
   then what is due soonest.
3. `TrainingViewModel` keeps a `TrainingSession`: the queue, and the exercise on the screen as a
   `DrillRun`. A run is a one-step `LessonSession` (an exercise of a lesson: try again, hint, show
   the answer) or a one-question `ExamSession` (a question of an exam: one try, then the
   explanation). So an exercise behaves exactly as where it comes from, `TrainingUi` gets the same
   `StepUi` out of it, and the parts of the lesson screen draw it.
4. The moment an exercise is over its result is stored, so leaving in the middle loses nothing.
   `ReviewSchedule` (core): right at the first try and without help on its day - one box up, and
   it comes back after 1, 3, 7, 16, 35 days; anything else - back to box 1, tomorrow, and once
   more at the end of this session. Every right answer counts for the daily goal;
   `TrainingStats` (core) keeps today's count, the goal and the days in a row.
5. Lessons and exams feed the training: finishing a lesson counts its exercises for the day
   (`LessonViewModel`), and the answers of an exam are stored as results, so that a question that
   went wrong comes back in the training (`ExamViewModel`).
6. The home screen shows the day: `HomeUi` makes a `TodayUi` (solved today, goal, days in a row,
   exercises waiting), `TodayCard` draws it with `ui/components/DayGoal.kt`.

**... a teaching game is played** (`app/feature/play`, `app/data/play`, `core/play`)

1. The setup page makes a `GameSetup` (core): the board (9, 13 or 19 lines), what the learner gets
   ahead (nothing; the first move without komi; 2 to 9 stones, placed by `HandicapStones`), the
   colour, and the opponent - a teacher, or the engine at full strength. "Start" makes a
   `TeachingGame` (core): the moves, how the game ended, and what the engine thought of every
   position it searched (a `Judgement` per position).
2. The game lives in `TeachingGameStore`, which writes it to a file after every change
   (`TeachingGameText`, core). A game survives leaving the screen and closing the app; the home
   screen offers to go on with it (`HomeUi.playOffer`).
3. `PlayViewModel` turns the saved game, the settings and the engine's state into a `Work`: the
   position the engine has to deal with. New work stops the running search. `GameThinker` does it:
   - **the engine's turn** - one search, then `EngineTurn` (core) chooses. At full strength it
     plays its first choice. The teacher does so too while the game is even or the learner is
     ahead; while it is ahead itself it plays the weakest move that still looks natural and gives
     back a few points at most. So a mistake of the learner is not the end of the game.
   - **the learner's turn** - a quiet search of the position, so that the review knows what the
     position was worth. If the learner moves before it has finished, the rough result is kept.
   - **the game is over** - the count and the review, see 5.
   The engine works for a game only while the play screen is open.
4. Every tap goes to the game, which answers with its next state (`play`, `pass`, `undo`,
   `resign`). Two passes end the game. It is counted from the engine's forecast of the final
   position, rounded to the nearest score a real game can have (`GameResult.counted`).
5. The review (`GameReview`, core) rates a move of the learner in two steps. First roughly, from
   what the game collected: the engine's number for the position before the move minus its number
   for the position after it. That finds the moves that may be mistakes - but the two numbers are
   not measured alike (one looks one move ahead, the other two), and in a one-sided position the
   difference can be ten points for the engine's own best move. So a move is called a mistake only
   after its **check**: `GameThinker` plays the engine's first choice instead, searches the board
   after it exactly as the board after the learner's move was searched, and the difference of
   these two numbers is what the move lost (`Check`, kept in `TeachingGame.checks` and saved with
   the game). `GameReview.next` names the searches that are still missing, one at a time: the
   count, the positions the engine had no time for, then the checks - six at most. The three
   checked moves that lost most - three points or more - become `Mistake`s: the position, the
   move that was played, and the engine's better moves. Then `GameThinker` writes the mistakes
   into the `MistakeBook` (a DataStore file of its own, "mistakes"; the newest 60 are kept).
6. `PlayUi` turns the game and the engine's work into a `PlayUiState`. The result page shows every
   mistake as a small board picture (`MistakePictures`); "See why" puts its position into
   `GameStore` and opens the analysis screen, and the daily training asks it as an exercise.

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
   KataGo is started for one board size (9, 13 or 19 lines). If the position has another one,
   `KataGoEngine` first starts it again - a second or two, and the state stays "ready" - because
   a small board is searched more than twice as fast by an engine started for it, and a larger
   board than it was started for would end KataGo (`engine/.../internal/BoardFit.kt`).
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
| a text | `app/src/main/res/values/strings_*.xml` (English), and the same name in `values-es/` (Spanish) and `values-ko/` (Korean). The tests say what is missing |
| a lesson: its boards, answers or words; add a lesson | `app/src/main/assets/course/` - text files, no code. [COURSE.md](COURSE.md) says how |
| what a lesson's step looks like, the buttons under it | `app/.../feature/lesson/` (`StepLayouts.kt`, `StepBody.kt`, `QuizOptions.kt`, `FeedbackPanel.kt`) |
| when a step counts as solved, what "Try again" and "Show the answer" do | `app/.../feature/lesson/LessonSession.kt` |
| what is drawn on a lesson's board | `app/.../feature/lesson/LessonBoard.kt` |
| which lesson comes next, how progress is stored | `app/.../data/course/CoursePath.kt`, `DataStoreProgressRepository.kt` |
| an exam question, how many questions a sitting asks, the pass mark | `app/src/main/assets/course/exams/` and `<language>/exams/` - text files, no code. [COURSE.md](COURSE.md), "Exams" |
| what an answer in an exam does ("one try", "I don't know"), when a sitting is over | `app/.../feature/exam/ExamSession.kt` |
| how the level test is put together, how many of 5 answers lead to the next level | `app/.../feature/exam/ExamPaper.kt` (`ExamPapers`) |
| the result page of an exam, the lessons it sends the learner back to | `app/.../feature/exam/ExamOutcome.kt`, `ExamResultView.kt`, `ExamRepeatList.kt` |
| how an exam file is read | `core/.../course/Exam.kt`; the checks: `ExamChecks.kt` |
| how often an exercise comes back in the daily training | `core/.../training/Review.kt` (`ReviewSchedule`: the days per box) |
| how many exercises a training session asks, how many of them are new | `TrainingViewModel.SESSION_SIZE`, `core/.../training/DrillPicker.kt` |
| the daily goals to choose from, how the days in a row are counted | `core/.../training/TrainingStats.kt` |
| which exercises the daily training can ask | `app/.../feature/training/TrainingDeck.kt` |
| what "right at the first try" means, when an exercise is asked once more in a session | `app/.../feature/training/DrillRun.kt`, `TrainingSession.kt` |
| the pages of the training screen | `app/.../feature/training/TrainingContent.kt`, `TrainingEndView.kt` |
| the "Today" card of the home screen, the dialog for the daily goal | `app/.../feature/home/TodayCard.kt`, `GoalDialog.kt`, `ui/components/DayGoal.kt` |
| how the training is stored on the phone | `app/.../data/training/` (`TrainingKeys.kt`; never rename a stored name) |
| the boards and handicaps a teaching game offers, the komi of a handicap game | `core/.../play/GameSetup.kt`, `HandicapStones.kt` |
| how the teacher chooses its move (points given back per move, what counts as a natural move), when the engine gives up | `core/.../play/EngineTurn.kt` |
| what the review calls a mistake (points lost, how many mistakes, how many moves it checks, which moves are right answers) | `core/.../play/GameReview.kt` |
| how a finished game is counted | `core/.../play/GameResult.kt`, `TeachingGame.kt` (`result`) |
| how long the engine thinks in a game, the shortest wait before its answer | `app/.../feature/play/Thinking.kt` (`GameSearch`), `GameThinker.kt` |
| the pages of the play screen: setup, game, result with the review | `app/.../feature/play/` (`SetupPage.kt`, `SetupChoices.kt`, `GamePage.kt`, `GameButtons.kt`, `ResultPage.kt`, `ReviewSection.kt`) |
| what is drawn on the picture of a mistake | `app/.../feature/play/MistakePictures.kt` |
| how a mistake of a game becomes an exercise of the training, and its words | `app/.../feature/training/OwnGameDrill.kt`, `OwnGameWords.kt` |
| how a game and its mistakes are stored on the phone, how many mistakes are kept | `core/.../play/TeachingGameText.kt`, `MistakeText.kt` (add parts at the end only), `app/.../data/play/` (`MistakeLines.KEPT`) |
| the card of the teaching game on the home screen | `app/.../feature/home/PlayCard.kt`, `HomeUi.kt` (`playOffer`) |
| the home screen, the question "where do you want to start?" | `app/.../feature/home/` |
| the list of lessons | `app/.../feature/learn/` |
| how a lesson file is read, a new kind of step | `core/.../course/` (`LessonParser.kt`, `StepDraft.kt`, `DiagramParser.kt`); the checks: `LessonChecks.kt` |
| a language: add one, or how the choice in the settings works | "Languages" below |
| how numbers are written ("52.3%" or "52,3 %") | `app/.../ui/text/Formats.kt`, `ShownLocale.kt` |
| the sentence shown when the engine fails | `app/.../ui/text/EngineFailureText.kt` and `engine_failure_*` in `strings_analysis.xml`; the kinds of failure: `engine/.../EngineFailure.kt` |
| a colour, the theme | `app/.../ui/theme/` (`Color.kt`, `BoardColors.kt`) |
| how the board, stones or marks are drawn | `app/.../ui/board/`, one file per layer (`StonesLayer.kt`, `SuggestionsLayer.kt`, ...) |
| showing only a part of the board, large | `app/.../ui/board/BoardViewport.kt`, `BoardWindow.kt` |
| what is drawn on the analysis board | `app/.../feature/analysis/BoardMarks.kt` |
| the list of suggested moves | `CandidateList.kt`, `CandidateMove.kt` |
| the explanation of a move: sentences | `explain/ReasonText.kt`, `strings_explain.xml` |
| ... which reasons are found | `explain/TacticalReasons.kt`, `explain/Comparison.kt`, `explain/RivalReasons.kt`, `core/.../insight/` |
| ... the pictures | `explain/Pictures.kt`, `explain/LocalArea.kt`, `ui/board/BoardWindow.kt`, `ui/board/BoardDiagram.kt` |
| what the engine is asked | `core/.../analysis/AnalysisRequest.kt`, `KataGoRequestWriter.kt` |
| what is read from the engine's answer | `core/.../analysis/AnalysisResult.kt`, `AnalysisResultReader.kt` |
| the engine's start settings (threads, memory) | `engine/.../internal/EngineConfigFile.kt` |
| the board sizes the engine is started for, and when it is started again | `engine/.../internal/BoardFit.kt`; the restart itself: `KataGoEngine.sessionFor` |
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
| licence texts shown in the app | `app/src/main/assets/licenses/` (`index.json` lists them and says in every language what each one is for) |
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

Where building the state takes more than a few lines, it has a file of its own without any
Android in it (`LessonUi.kt`, `HomeUi.kt`, `LearnUi.kt`, `ExamUi.kt`, `PlayUi.kt`, `BoardMarks.kt`), and that
file has the tests.

## Languages

The app is written in English (US), Spanish and Korean. Android picks the texts by the phone's
language; every other language gets English. *Settings > Language* chooses one for this app alone.

| What | Where |
|---|---|
| the texts | `app/src/main/res/values/` (English), `values-es/`, `values-ko/`: one `strings_<screen>.xml` per screen, the same names in every folder |
| the languages of the settings, each named in its own words | `app/.../data/AppLanguage.kt` |
| the control in the settings | `app/.../feature/settings/LanguageSettings.kt` |
| giving the window the chosen language | `MainActivity.attachBaseContext` with `ChosenLanguage.kt`. It happens before anything is drawn. When another language is chosen, `MainActivity` builds the window again (`recreate`); the screens keep their state, as after a rotation |
| the list for the phone (Android 13 and newer: "App languages") | `app/src/main/res/xml/locales_config.xml` |
| numbers | `ui/text/Formats.kt`: written the way of the language on the screen, with the phone's country if it has one for that language |
| texts that are not string resources | what each licence is for: `assets/licenses/index.json` (`usedFor_es`, `usedFor_ko`). Names of networks added later: `feature/settings/ModelNames.kt` |
| the lessons | `assets/course/en/`, `es/`, `ko/`: one folder per language ([COURSE.md](COURSE.md)). The screens ask for the language of the texts on the screen (`ui/text/CourseLanguage.kt`) |

Left in English on purpose: the licence texts (legal texts), the engine log on the About screen,
and the engine's own words after a failure. A failure is first said in the user's language
(`EngineFailureText.kt`); KataGo's technical text follows in small print.

**Adding a language** (say French, tag `fr`):

1. Copy the `strings*.xml` files of `res/values/` into a new folder `res/values-fr/` and translate
   the texts. Keep the names and the placeholders (`%1$s`, `%2$d`), and set `language_tag` to `fr`.
   A tag with a country, `pt-BR`, has the folder `values-pt-rBR`.
2. Add the language to `AppLanguage.kt`: its tag and its name in its own words.
3. Add it to `res/xml/locales_config.xml`, and to `localeFilters` in `app/build.gradle.kts`. That
   list says which languages are packed into the APK: without it the libraries bring their own
   texts in some 80 languages, and a phone set to "French, then Spanish" would be shown the app's
   English texts instead of the Spanish ones.
4. Add a `usedFor_fr` line to every entry of `assets/licenses/index.json`.
5. Translate the lessons: copy `assets/course/en/` to `assets/course/fr/` ([COURSE.md](COURSE.md)).
6. Run the tests (`build-apk.bat test`). `TranslationsTest` names every text, placeholder, folder
   or line that is missing - also later, when a text is added in English only - and
   `CourseContentTest` does the same for the lessons.

## House rules

- **Small files.** One job per file; aim for under 150 lines, never much over 200. When a file
  grows, split it.
- **Say why.** Every file starts with a short comment that says what it is for, in plain words.
- **Numbers have names.** A limit like "at most 8 stones in a picture" is a named constant with a
  comment, next to the code that uses it.
- **Texts are not in code.** They are string resources, in English, Spanish and Korean; a test keeps
  the three complete (see "Languages").
- **Lessons are not in code.** They are text files that a Go teacher can write and a translator
  can translate; a test plays every one of them through by the rules ([COURSE.md](COURSE.md)).
- **Nothing from the internet at run time.** No INTERNET permission, no downloads.
- **Nothing from the internet at build time** either: see `offline/README.md`.
- **Nothing installed.** The build tools are in `toolchain/`; scripts must not rely on anything
  outside the project folder.

## Tests

| Module | Command | What is tested |
|---|---|---|
| core | `gradlew :core:test` | rules, SGF, engine protocol (against recorded real answers), move facts, reading lesson files, judging the answers to a problem, the rules of the daily training (when an exercise comes back, the daily goal and the days in a row, picking a session), the teaching game (setups and handicap stones, the teacher's move, rating the learner's moves, the review with its checks and its mistakes, the saved text) |
| engine | `gradlew :engine:testReleaseUnitTest` | config file, network catalogue, query bookkeeping; the rule for the board size, and - with a scripted KataGo (`FakeNative`) in place of the real one - starting again for another board, searches that run during it, callers that go away, an engine that ends, and that no board ever reaches an engine too small for it |
| vision | `gradlew :vision:testReleaseUnitTest` | reading the recogniser's answers, growing a grid and moving it onto the lines (also on real photos), the proof of a doubted grid, cutting a plain margin away, contrast repair, choosing a reading, the line check |
| app | `gradlew :app:testDebugUnitTest` | suggestions, explanations, board geometry and windows, grid projection, the three languages being complete, how numbers are written, the stored settings; the whole course (every lesson and every exam question playable by the rules and complete in every language), what a tap does in a lesson, which lesson comes next; an exam from its first page to the stored result, the level test, picking up an interrupted sitting; the daily training from the first exercise to the result, what it stores, and that it finds every exercise of the course; a teaching game from the setup to the review against a scripted engine, what is saved of it, and its mistakes as exercises of the training |

`gradlew test` runs them all (on an empty Windows computer: `build-apk.bat test`). The C++ parts
and the screens themselves are tested by hand on a phone or an emulator.
