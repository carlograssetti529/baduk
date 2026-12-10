# The learning course

Baduk Lens teaches Go in lessons, from the first stone to studying with the engine. A lesson is a
handful of **steps**: pages that explain something with a board picture, and exercises the learner
answers on the board or by choosing an answer.

**A lesson is text files, not code.** To add or improve one you edit files in
`app/src/main/assets/course/`. The tests then check every board, every answer and every language.

Contents: [the files](#the-files) · [a lesson's boards](#the-lesson-file-boards-and-answers) ·
[a lesson's words](#the-text-file-the-words) · [adding a lesson](#adding-a-lesson) ·
[adding a language](#adding-a-language) · [what the tests check](#what-the-tests-check) ·
[the code](#the-code) · [what is in the course](#what-is-in-the-course-now)

## The files

```
app/src/main/assets/course/
  index.txt                           the levels, chapters and lessons, in order
  lessons/<level>/<lesson>.lesson     the boards and answers of a lesson - no words
  en/names.txt                        the names of the levels and chapters, in English
  en/<level>/<lesson>.txt             the words of a lesson, in English
  es/...   ko/...                     the same in Spanish and in Korean
```

The four levels are `beginner`, `intermediate`, `expert` and `pro`. A name such as `double-atari`
is the lesson's id: the same word in `index.txt`, in the file names, and on the first line of the
lesson file. Ids are written in small letters, digits and `-`.

Boards and words are kept apart so that a translator never touches a board, and a board is drawn
only once for all languages.

`index.txt` lists one thing per line:

```
level beginner
chapter first-steps
lesson the-board
lesson liberties
chapter working-together
lesson connect-and-cut
```

## The lesson file: boards and answers

```
# Lines that start with "#" are comments.
lesson capture

page atari                 a step: its kind (page, play, quiz, tap) and its name
board 9                    a board of 9 x 9 lines, followed by its 9 rows
  . . . . . . . . .
  . . . . . . . . .
  . . . . . . . . .
  . . . . X . . . .
  . . . X O X . . .
  . . . . * . . . .
  . . . . . . . . .
  . . . . . . . . .
  . . . . . . . . .
```

### The board picture

| Symbol | Meaning |
|---|---|
| `.` (or `,`) | an empty point |
| `X` `O` | a black stone, a white stone |
| `B` `W` | a black / white stone with a mark (a triangle): "the stones the text is about" |
| `a` - `z` | a letter on an empty point, to talk about it in the text |
| `1` - `9` | moves in the order they are played. Move 1 belongs to the side to move |
| `*` | an empty point with a ring around it |

Blanks between the symbols do not count. Under the board these lines may follow:

| Line | Meaning |
|---|---|
| `to-play white` | White moves first (Black does if nothing is said) |
| `ring E5 a` | rings around more points - also around stones |

A point is written as a number or a letter of the picture (`1`, `a`) or the way players name it
(`E5`; A1 is bottom-left, and there is no column "I").

**Boards of 13 and 19 lines** work the same way (`board 19`). To show only a corner, large:

```
board 19 top-right 9       also: top-left, bottom-left, bottom-right
  . . . . . . . . .        9 rows of 9 points: the corner only
  ...
```

A `page` or a `quiz` may be written **without a board** - for a step that is only words.

### The four kinds of step

**`page`** - the learner reads. Numbered moves are drawn as numbered stones; stones they capture
are drawn faintly.

**`play`** - a problem: the learner plays against the lesson. The numbers on the board are the
answer, and they are not shown: the odd ones are the learner's moves, the even ones the lesson's
replies. Here Black gives atari with 1, White runs with 2, and Black takes two stones with 3:

```
play chase
board 9
  . . . . . . . . .
  (six more empty rows)
  . a 1 X . . . . .
  . X O 2 3 . . . .
wrong D1 C2
wrong a
wrong 1 2 a =late
```

These lines may follow the board of a problem:

| Line | Meaning |
|---|---|
| `wrong D1 C2` | a mistake, and the lesson's reply to it. The text `wrong.d1` explains it |
| `wrong a` | a mistake without a reply (`wrong.a`) |
| `wrong 1 2 a =late` | a mistake later on: after moves 1 and 2, playing "a" is wrong. `=late` gives it a name of its own (`wrong.late`) |
| `right P17 O17` | more first moves that are right, one point each |
| `line B3 G3 B2` | another whole right line: move, reply, move ... |
| `goal capture` | every first move that captures a stone is right, listed or not |

- In a `wrong` line the learner's **last** move is the mistake. Its name is that move as written,
  in small letters (`d1`, `a`), or the word after `=`.
- `goal` is one of `capture` (takes at least one stone), `atari` (leaves stones of the opponent
  with one liberty, with a stone that cannot be taken at once) or `save` (stones that could be
  captured have more than one liberty afterwards). The rules decide, so the file need not list
  every such move.
- A move the lesson does not know is wrong.

**`quiz`** - a question with answers to choose from: `options 3` and `answer 2` (the second one is
right). The answers' words are in the text file.

**`tap`** - "tap the stone that ...": `right E5 F6` lists the points that are right.

## The text file: the words

```
title: Capturing stones
about: Take away the last liberty and the stones are yours.

[atari]
title: One liberty left: atari
text: Black has taken three of the white stone's four liberties. Only one is left, at the ring.

  A line that begins with blanks goes on with the text above it. An empty line in between
  starts a new paragraph.

[one]
ask: Your turn. Capture the white stone.
right: Captured! You filled its last liberty.
wrong: The white stone is still there. Find its last empty neighbour.
hint: Three of its four neighbours are black already.
```

`title` and `about` at the top are shown in the list of lessons. `[atari]` starts the words of the
step called `atari`. A name (`text`, `ask` ...) stands at the very start of a line.

| Step | Needs | May also have |
|---|---|---|
| `page` | `text` | `title` |
| `play` | `ask`, `right`, `wrong` | `hint`, and `wrong.<name>` for a mistake the lesson file names |
| `quiz` | `ask`, `right`, `wrong`, and `1`, `2` ... - one per answer | `hint` |
| `tap` | `ask`, `right`, `wrong` | `hint` |

`right` and `wrong` are what the learner reads after answering: say *why*, not only "correct".

`names.txt` has the names of the levels and chapters:

```
level.beginner: Beginner
level.beginner.about: New to the game? Start here.
chapter.first-steps: First steps
```

## Adding a lesson

1. Add `lesson <id>` to `index.txt`, under its level and chapter. (A new chapter also needs its
   name in every `names.txt`.)
2. Write `lessons/<level>/<id>.lesson`. Start from a lesson that is close to what you want.
3. Write `en/<level>/<id>.txt`, then the same file under `es/` and `ko/`.
4. Run the tests: `build-apk.bat test` (or `gradlew :app:testDebugUnitTest`). They name the file,
   the step and the line of everything that is wrong.
5. Read `app/build/course-review.txt`, which the tests write: every board as the learner sees it,
   and every answer played out. Check each problem as a player would - the tests know the rules of
   Go, but not whether a move is *good*. Prefer positions whose answer the rules can prove
   (a capture, a ladder that runs to the edge) or that every textbook agrees on.

Nothing has to be changed in the code, and nothing is downloaded: the lessons are packed into the
APK with the rest of `assets/`.

## Adding a language

The course speaks the languages of the app (`docs/ARCHITECTURE.md`, "Languages"). For a new one,
say French: copy `en/` to `fr/` and translate every file. A text that is missing in a language is
shown in English, so the app keeps working while a translation is under way - but the tests ask
for every text in every language of the settings.

Keep the Go words of a language the same in all lessons. The Spanish texts use libertad, atari,
ojo, ojo falso, escalera, red, ko, amenaza de ko, seki, retrocaptura (snapback), sacrificio
(throw-in), sente, gote; the Korean texts use 활로, 단수, 집, 옥집, 축, 장문, 패, 팻감, 빅, 환격,
먹여치기, 선수, 후수.
A lesson may quote a button of the app ("Scan board"); use the button's words in that language
(`res/values-*/strings_*.xml`).

## What the tests check

`CourseContentTest` (app) reads the course as it is in the source folder:

- every lesson of `index.txt` has its file, and no file is left over;
- every board has the right number of rows and points, and every move named in a lesson exists;
- every numbered move, every right line and every reply to a mistake is allowed by the rules of Go;
- every problem can be solved, and a quiz's answer is one of its options;
- every step has the words it needs, in English, Spanish and Korean, and no words for steps or
  mistakes that do not exist;
- a translation has the same texts per step as the English original;
- every level and chapter has a name in every language.

The parsers and the problem logic have their own tests in `core` (`core/src/test/.../course/`).

## The code

| What | Where |
|---|---|
| reading the files: index, boards, answers, words | `core/.../course/` (`CourseIndexParser`, `LessonParser`, `StepDraft`, `DiagramParser`, `KeyedText`, `LessonTexts`) |
| a problem while it is played: right, wrong, the lesson's reply | `core/.../course/PlayProgress.kt`, `SolutionTree.kt`, `ProblemGoal.kt` |
| the checks on a lesson | `core/.../course/LessonChecks.kt` |
| reading the course from the APK; the learner's progress | `app/.../data/course/` (`CourseRepository`, `ProgressRepository`, `CoursePath` = which lesson is next) |
| the home screen: the course card, "where do you want to start?" | `app/.../feature/home/` |
| the list of lessons | `app/.../feature/learn/` |
| a lesson on the screen | `app/.../feature/lesson/` - see below |
| the texts of these screens (buttons, "Right!") | `res/values*/strings_home.xml`, `strings_learn.xml` |

Inside `feature/lesson/`:

| File | Job |
|---|---|
| `LessonSession.kt`, `StepProgress.kt` | the rules of a lesson: what a tap or an answer does, when "Next" is allowed. No Android, fully tested |
| `LessonBoard.kt` | what is drawn on the board of a step (numbered stones, letters, rings, the learner's stone before the reply) |
| `LessonUi.kt`, `LessonUiState.kt` | the words and buttons of a step, as plain data |
| `LessonViewModel.kt` | loads the lesson, waits a moment before the lesson's reply, marks the lesson as done |
| `StepLayouts.kt` | upright: board above the text; on its side: board on the left |
| `StepBody.kt`, `QuizOptions.kt`, `FeedbackPanel.kt`, `LessonTopBar.kt`, `LessonEndView.kt` | the parts of the screen |

The board itself is the app's usual `GoBoardView` (`ui/board/`). Two things were added for the
lessons: letters on empty points (`PointLettersLayer.kt`) and showing a corner of the board large
(`BoardViewport.kt`).

## What is in the course now

24 lessons with 162 steps; 73 of the steps are exercises. Every level is open from the start.

| Level | Chapter | Lessons |
|---|---|---|
| **Beginner** - from the first stone to the first whole game | First steps | The board and the stones · Liberties · Capturing stones · Atari: attack and escape |
| | Stones that work together | Connect and cut · Double atari |
| | Special rules | Forbidden moves · Ko |
| | Life and death | Two eyes |
| | Catching stones | The ladder · The net |
| | Your first game | Territory and the end of the game · Your first moves |
| **Intermediate** - shapes and habits that win fights | Living shapes | The vital point · False eyes |
| | Fighting | The snapback · Capturing races · Seki |
| | The opening | Opening principles |
| **Expert** - for club players | The endgame | Sente and gote |
| | The whole board | Thickness · Ko fights |
| **Pro** - study the way professionals do today | How to study | Study with the engine |
| | The modern opening | The early 3-3 invasion |

Ideas for the next lessons, in the order a learner needs them: good shape (the tiger's mouth, the
bamboo joint, the empty triangle), shortage of liberties and "connect and die", throw-ins in a
capturing race, races between a group with an eye and one without, more life-and-death shapes (the
corner, the second line), the monkey jump and other endgame moves with their values, invasion and
reduction, the common joseki of the 4-4 and 3-4 points, and reviewing one's own game with the
engine step by step.
