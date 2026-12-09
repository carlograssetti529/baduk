# vision - reading a board from a photo

This module finds a Go board in a photo and says which stones are on it. It runs entirely on the
phone. The hard work is done in C++ with OpenCV; a Kotlin layer checks the result and repairs
what it can.

## How the app uses it

```kotlin
val recognizer = BoardRecognizers.create()
when (val result = recognizer.recognize(photo)) {            // finds the board by itself
    is RecognitionResult.Found -> result.board, result.corners, result.needsCheck, result.unsure
    is RecognitionResult.NotFound -> result.reason
}
recognizer.recognizeWithCorners(photo, corners, boardSize)    // the user placed the corners
```

`BoardRecognizer.kt` and `RecognitionResult.kt` are the whole public surface. Everything in
`internal/` is private to the module.

## How a photo is read

| Step | What happens | Where |
|---|---|---|
| 1 | The photo is scaled down to at most 1280 pixels, in steps of a half so that thin lines survive. | `BgrImage.kt`, `PictureSize.kt` |
| 2 | The C++ recogniser looks for the grid in several ways, picks the best candidate, and reads the stones. | `src/main/cpp/gobanrecog/` |
| 3 | **Grid check.** The grid is compared with the dark lines of the picture. If a grid slid onto the lines fits clearly better, it replaces the recogniser's. | `GridRepair.kt`, `GridSlide.kt`, `GridSearch.kt`, `LineFit.kt` |
| 4 | **Second look.** The board is cut out flat and the stones are read again, with a certainty for every point. If the reading is doubtful, copies with repaired contrast are read as well and the most believable reading wins. | `SecondLook.kt`, `ContrastRepair.kt`, `BestReading.kt`, `StoneReading.kt` |
| 5 | **Line check.** A "white stone" through which the grid lines can be seen is not a stone: it is taken away and marked as doubtful. | `LineCheck.kt`, `GridLines.kt` |
| 6 | The result goes to the app: the board, the corners, the doubtful points (orange rings), and `needsCheck` - "ask the user to look it over". | `RecognitionMapper.kt` |

Steps 3 to 5 exist because of photos the recogniser alone got wrong. They are described below
with the numbers that were measured, so that you can judge a change.

### Step 3: the grid check

*The problem.* In photos of a screen or of a printed diagram the recogniser sometimes puts its
grid a line too far at one corner, or one whole line beside the board. It still reports success,
and dozens of stones are read at wrong points.

*The measure* (`LineFit`). Every piece of grid line between two neighbouring points is looked at in
three places. There the picture should be darker on the line than a little (0.22 cells) to both
sides of it. The differences are added up; one place counts at most 40 steps of brightness.

*The search* (`GridSlide`, `GridSearch`). Starting from the recogniser's grid, corners are moved -
one corner, one side or the whole grid at a time - and a move is kept if the fit gets better:

1. big steps of half and whole cells (up to 2) in every combination, always the best one of all;
2. small steps of 0.25, 0.12 and 0.06 cells;
3. the whole grid by one to three lines in any direction;
4. all of that again until nothing helps (it never needed more than three rounds).

*The decision* (`GridRepair`). The slid grid replaces the recogniser's grid only if

- lines are really seen under it: 2 steps of brightness or more on average (real photos have 3 or
  more, a clear diagram 25), and
- it fits at least **1.10 times** as well - or, if a corner moved by half a cell or more (so that
  it is another grid, not a nudge), at least **1.02 times** as well.

A grid the user placed by hand is never moved. A result with a moved grid always has `needsCheck`.

*Measured.*

| Start | Pictures | Result |
|---|---|---|
| the right grid | 65 test pictures | fit gains at most 1.05, corners move at most 0.06 cells: never replaced |
| one corner pushed 1.2 cells off | 65 | comes back to the right grid every time (within 0.13 cells) |
| one whole line off (5 directions) | 50, so 250 starts | found again every time; the gain is 1.008 to 1.20, in 13 of 250 below 1.02 - those stay as they were |
| a photo of a screen, changed in 33 ways (size, JPEG, brightness, contrast, margin, turned) | `testdata/screen0001` | wrong points in all variants together: **530 before, 9 after**; in 2 more variants the recogniser finds no board at all |

The last line is the case this step was made for; `ScreenPhotoGridTest` keeps it working. The
check costs about 0.2 seconds on a PC and 0.6 when it repairs; a phone needs a few times longer.

### Step 4: the second look

*The problem.* The recogniser gives one number for a whole board - the certainty of its least
certain point - and gives up below a limit. Washed-out photos (a bright screen, haze) ended as
"could not read the board", or with white stones seen as empty.

*What it does.* The board is cut out flat, 32 pixels from line to line. The stones are read again
with a certainty for every point, so the app can show the board with only the doubtful points
marked. If the reading is not solid, the contrast of the picture is repaired in four strengths
(1.0, 1.5, 2.0, 3.0), each copy is read, and `BestReading` takes the most believable one: not
lopsided (black and white about equal), fewest doubtful points, highest certainty.

*Measured* on the 65 test pictures: 974 wrong points before, 428 after; 15 pictures better, 3 a
little worse, 47 the same.

### Step 5: the line check

*The problem.* White stones are recognised mostly by their colour. Coloured stripes on a photo of
a screen, or a white strip beside the board, were read as white stones on empty points.

*What it does.* A stone hides the grid lines under it. For every point `GridLines` measures how
well the lines can be seen close to the point (4 to 11 pixels from it), in the arm of the cross
that is seen worst. If, at a "white stone", that is at least 0.6 times as clear as at a typical
empty point of the same board, the stone is taken away and the point is marked as doubtful.

*Measured* on the 65 test pictures: 428 wrong points before, 363 after; 65 false white stones
removed, no real one. (At 0.5 instead of 0.6 one real stone that lies beside its point was removed.)

## What still goes wrong

- A grid one whole line off whose fit is less than 2 percent worse than the right one stays.
- If the recogniser finds no board at all, the app asks the user to drag the four corners.
- A wrong board size (19 x 19 read as 13 x 13) is not repaired.
- Very pale or very dark photos still lose stones; the user sees orange rings and the note
  "please check".
- Parts of the board outside the photo are read as whatever is there.

## The test pictures

`testdata/` holds photos as raw pixels - 3 bytes per pixel (blue, green, red), row after row, no
header. `cv2.imread(file).tofile(raw)` in Python makes such a file.

| File | Width x height | What |
|---|---|---|
| `img0811.bgr.raw` | 602 x 626 | a blurred photo of a real 19 x 19 board with about 100 stones; the board fills the picture |
| `img0820.bgr.raw` | 960 x 1280 | an empty 9 x 9 board on a wooden floor |
| `img0821.bgr.raw` | 960 x 1280 | the same 9 x 9 board with four stones |
| `img0822.bgr.raw` | 1280 x 1228 | a 19 x 19 board with printed coordinates, the reflection of a lamp, and seven stones |
| `screen0001.bgr.raw` | 800 x 774 | a photo of a computer screen that shows a 19 x 19 diagram: coloured stripes, turned a little. `screen0001.rows.txt` says what is on the board (`B` black, `W` white, `.` empty) |

The numbers above were measured with these photos and with copies of them made worse on purpose
(blur, haze, noise, brighter, darker, smaller, JPEG), 65 pictures in all.

## Trying the recogniser without a phone

`CMakeLists.txt` also builds `gobanrecog_cli`, the recogniser as a command-line program:

```
gobanrecog_cli <file.bgr.raw> <width> <height> --debug-json
gobanrecog_cli <file.bgr.raw> <width> <height> --quad x0,y0,x1,y1,x2,y2,x3,y3 --size 19
```

The C++ build makes it together with the library: after `tools\update-native-libs.bat` it is at
`vision/build/intermediates/cxx/RelWithDebInfo/<some letters>/obj/<processor>/gobanrecog_cli`.
It is a program for Android: copy it to an emulator with `adb push` and run it in `adb shell`.
The x86_64 program also runs on Linux, and in the Windows Subsystem for Linux, when it is linked
with `-static`.

## What is where

| Path | What |
|---|---|
| `src/main/kotlin/.../BoardRecognizer.kt`, `RecognitionResult.kt` | What the app sees. |
| `.../internal/NativeBoardRecognizer.kt` | The steps above, in order. Writes one line per photo to the log (`adb logcat -s BadukLensVision`). |
| `.../internal/RecognizerNative.kt` | The door to the C++ code. |
| `src/main/cpp/gobanrecog/` | The recogniser. Copied from another project; `SOURCE.txt` there says from where and what was changed. |
| `src/main/cpp/jni/` | The bridge between Kotlin and C++. |
| `third_party/` | OpenCV and the recogniser's upstream folder (`third_party/SOURCE.txt`). |
| `prebuilt/lib/<processor>/libbaduk_vision_jni.so` | The compiled library that a normal build packs. |
| `src/test/` | Unit tests of everything in Kotlin; they run on a PC in seconds. |

## Where OpenCV comes from

`third_party/OpenCV-android-sdk` is the official "OpenCV Android SDK" package, version 5.0.0,
with the parts this module does not link removed. The details are in `third_party/SOURCE.txt`.
OpenCV is linked statically, so only the functions the recogniser really calls end up in the app.

## Changing the C++ code

A normal build packs `prebuilt/lib`. After changing C++ code run `tools\update-native-libs.bat`
(see `docs/BUILDING.md`, section 5). `prebuilt/sources.sha256` is a checksum of the sources the
libraries were built from; the build warns when they differ.
