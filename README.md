# Baduk Lens

An Android app for baduk (Go). It teaches the game in lessons, from the first stone to studying
with an engine - and it reads a real board through the camera, shows the best move and explains
why it is the best.

**Everything runs on the phone.** The Go engine (KataGo) and its neural networks are inside the
app. Nothing is sent anywhere: the app does not even ask for the internet permission.
The engine prepares itself for the board in use (9, 13 or 19 lines), so a small board is searched
faster than a large one. Measured with the strong network, a short game on a 9-line board needed
21 seconds of engine time instead of 55.

## What the app does

**Learn** - a course in four levels: Beginner, Intermediate, Expert and Pro. A lesson explains one
idea with board pictures and then lets the learner try it: play the move on the board, tap the
right stone, or choose an answer. Every answer is explained, right or wrong. The app remembers
what is done and offers the next lesson. Now 36 lessons with 120 exercises; a lesson is a few
text files, so adding one needs no programming ([docs/COURSE.md](docs/COURSE.md)).

**Exams** - every level ends with an exam: questions picked at random, one try each, the solution
explained after every answer, and at the end the score and the lessons to look at again. A
**level test** on the home screen asks questions of every level, easiest first, and tells a new
user where to start. Now 87 exam questions.

**Daily training** - a few minutes a day: ten exercises from the lessons the learner has
finished, with the exam questions about them. An exercise answered right comes back after a day,
then after 3, 7, 16 and 35 days; a mistake brings it back at the end of the session and the next
day. A daily goal (5 to 30 exercises) and the count of days in a row keep the habit going.

**Teaching games** - play the engine on a board of 9, 13 or 19 lines, even or with up to 9 stones
ahead. As a *teacher* it plays honest moves and gives a few points back while it is ahead, so the
game stays close; at *full strength* it plays its best move every time. After the game the app
counts it and shows the learner's three biggest mistakes, each with the move that was better.
Before it calls a move a mistake, the engine plays its own move in that position and compares
what comes of the two. Those positions go into the daily training and come back until the
learner finds the move.

**Analyse your own games:**

1. **Scan** - take a photo of a board (or pick one from the gallery, or share one from another app).
   The app finds the grid and the stones. You compare the result with the photo, tap any point that
   is wrong, and say whose turn it is. Points that were hard to read get an orange ring.
2. **Analyse** - the engine searches the position and lists the best moves, each with its chance of
   winning and the expected score. The board shows them as letters A, B, C ...
3. **Explain** - tap a move in the list. A card opens with two board pictures and the reasons in
   words: what happens if you play there, what happens if the opponent gets there first, how many
   points the move is worth, and how it compares with the other moves.
4. Also: play moves, undo, pass, edit the board by hand, share the position as an SGF file,
   settings (rules, komi, strong or fast network, number of playouts).

Everything - screens and lessons - is in English, Spanish and Korean: the app follows the phone's
language, or the one chosen in *Settings > Language*.

## Build it

The project builds on a Windows computer with **nothing installed and no internet**. Java, the
Android SDK, Gradle, every library, all C++ sources, the C++ compiler, the neural networks and
ready-made native libraries are in this folder.

1. Copy the folder to a short path without spaces, such as `C:\baduk`.
2. Double-click `build-apk.bat` (the first build takes 5 to 15 minutes).
3. The app is then at `app\build\outputs\apk\debug\app-debug.apk`. Copy it to a phone, or connect
   the phone by USB and run `install-apk.bat`.

Everything else about building - other systems, Android Studio, changing the C++ code, new
versions: [docs/BUILDING.md](docs/BUILDING.md).

Keep the Git repository **private**: the folder `toolchain/` holds parts of the Android SDK that
may be used but not handed on to others ([toolchain/README.md](toolchain/README.md)).

## Change it

[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) has a "where to change what" table.
[docs/COURSE.md](docs/COURSE.md) explains how to write a lesson - it needs no programming.
The code is kept in many small files, one job each, on purpose - please keep it that way.

## The folders

| Folder | What is in it |
|---|---|
| `app/` | The screens (Kotlin, Jetpack Compose), and the lessons of the course (`app/src/main/assets/course/`). |
| `core/` | Plain Kotlin without Android: board, rules of Go, SGF, the engine's text protocol, facts about moves, reading lessons and judging answers, the rules of the daily training, the teaching game and its review. |
| `engine/` | KataGo (C++), the two neural networks, and the Kotlin code that talks to the engine. |
| `vision/` | Reading a board from a photo (C++ with OpenCV) and its Kotlin code. |
| `gradle/` | The Gradle distribution (in two pieces), the list of versions, and two build scripts. |
| `offline/` | The project's own copy of every plugin and library ([offline/README.md](offline/README.md)). |
| `toolchain/` | Java, the Android SDK and the C++ tools for Windows ([toolchain/README.md](toolchain/README.md)). |
| `tools/` | Scripts for the rare jobs: compiling the C++ code, refilling `offline/`, packing large files. |
| `docs/` | Build guide, code map, and the guide to writing lessons. |
| `branding/` | Logo and colours. |
| `research/` | The study of reference projects done before the app was written. |

## Licences

The app's own code is yours. It contains software by others: KataGo (MIT-style licence), its neural
networks (licence of katagotraining.org), Eigen (MPL 2.0), OpenCV (Apache 2.0) and the board
recogniser from the KataGo iOS project (MIT). The app shows all licence texts under
*Settings > About > Licences*; the files are in `app/src/main/assets/licenses/`.
