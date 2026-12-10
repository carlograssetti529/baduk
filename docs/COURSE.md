# The learning course

Baduk Lens teaches Go in lessons, from the first stone to studying with the engine. A lesson is a
handful of **steps**: pages that explain something with a board picture, and exercises the learner
answers on the board or by choosing an answer.

**A lesson is text files, not code.** To add or improve one you edit files in
`app/src/main/assets/course/`. The tests then check every board, every answer and every language.

Contents: [the files](#the-files) · [a lesson's boards](#the-lesson-file-boards-and-answers) ·
[a lesson's words](#the-text-file-the-words) · [adding a lesson](#adding-a-lesson) ·
[exams](#exams) · [adding a language](#adding-a-language) ·
[what the tests check](#what-the-tests-check) · [the code](#the-code) ·
[what is in the course](#what-is-in-the-course-now)

## The files

```
app/src/main/assets/course/
  index.txt                           the levels, chapters and lessons, in order
  lessons/<level>/<lesson>.lesson     the boards and answers of a lesson - no words
  en/names.txt                        the names of the levels and chapters, in English
  en/<level>/<lesson>.txt             the words of a lesson, in English
  exams/<exam>.exam                   the questions of a level's exam - boards and answers
  en/exams/<exam>.txt                 the words of an exam, in English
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
exam beginner-exam
```

The `exam` line belongs to the level above it; a level has one exam or none ([Exams](#exams)).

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
The app writes "Right!" or "Not quite" above them, so do not begin the text with the same word
("Right. Black gets ..."): begin with the reason.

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

A new lesson should also be asked about in its level's exam: add one or two questions
([Exams](#exams)).

## Exams

Every level ends with an exam. It shows the learner whether the level's lessons have stuck, and
names the lessons to look at again. The **level test** on the home screen is put together from the
same questions: it has no file of its own.

**How a sitting goes.** The app picks some of the exam's questions at random and asks them in
random order, so a second sitting is not the first one again. Every question has one try and no
hint; "I don't know" counts as a wrong answer. After each answer the app says whether it was right,
shows the solution on the board and explains it. At the end the learner sees the score, whether
that passed, and the lessons of the questions that went wrong. The best sitting is remembered.

**The exam file** `exams/<exam>.exam` is written like a lesson file, with three differences:

```
exam beginner-exam
# How many questions one sitting asks (all of them if this line is missing),
# and how many per cent of them must be right to pass (80 if this line is missing).
ask 15
pass 80

quiz side-liberties
# The lesson that teaches this. It is offered again after a wrong answer.
from liberties
board 9
  ...
options 3
answer 2
```

- the first line is `exam <id>`, and `ask` and `pass` may follow it;
- there are only questions: `play`, `quiz` and `tap` steps, no `page`;
- every question says `from <lesson>`: a lesson of the same level, or of an easier one.

Write more questions than `ask` asks for - about half as many again - so that sittings differ.

**The words** are in `<language>/exams/<exam>.txt`: `title` and `about` for the exam, and for
every question

```
[side-liberties]
ask: How many liberties does the black stone on the side have?
1: Two
2: Three
3: Four
explain: A stone on the side has three neighbours, so it has three liberties.
```

`ask` is the question, `1:` ... are the answers of a quiz, and `explain` is shown after the answer,
right or wrong - so it must explain the solution without saying "right" or "wrong". An exam has no
`hint`, `right` or `wrong` texts.

**The level test** asks 5 questions of every level's exam, easiest level first. With at least 4
of the 5 right it goes on to the next level; otherwise it stops and recommends that level. So
every exam needs at least 5 questions, and a good exam question can be answered without having
seen the lesson's own diagram.

**Adding a question:** write the step in the `.exam` file with its `from` line, its words in all
three languages, run the tests, and read the `EXAM` part of `app/build/course-review.txt`.
Spread the right answers of the quizzes over the places 1, 2 and 3 - the tests refuse an exam
whose answers are nearly always in the same place.

## The daily training

The app asks the exercises again, a few every day, so that the learner does not forget them
("Daily training" on the home screen). There is nothing to write for it: every exercise of a
lesson and every question of an exam is in the training as soon as the learner has finished the
lesson it belongs to - for an exam question that is the lesson of its `from` line.

In the training an exercise behaves as in its lesson (try again, hint, show the answer) and a
question as in its exam (one try, then the explanation), with the same words. So a good `wrong`
text and a good `explain` text are read more than once: they are what the learner sees each time
the exercise comes back.

The phone remembers every exercise under the ids of its lesson and its step (`liberties/count`),
and every question under the ids of its exam and the question (`beginner-exam#ladder`).
**Do not rename an id that has been released.** Nothing breaks, but the learners' phones take a
renamed exercise for a new one, and a renamed lesson for one that was never done.

The training also asks positions that are in no file of the course: the mistakes of the learner's
own teaching games. The review of a game names up to three of them, and each becomes an exercise
- the position before the mistake, "find the better move" - with one try, like a question of an
exam. The phone remembers it under the game and the number of the move (`game:rs-37`). Its few
words are texts of the app, not of the course: `training_own_*` in `strings_training.xml`.

How often an exercise comes back, how many a session asks and the daily goals are in the code:
[ARCHITECTURE.md](ARCHITECTURE.md), "Where to change what".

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
- no answer text begins with the verdict the app writes above it ("Right!", "Not quite");
- every level and chapter has a name in every language.

`ExamContentTest` (app) does the same for the exams, and also checks that

- every level has an exam, with more questions than one sitting asks;
- every question names a lesson (`from`) that exists and that the learner has met by then;
- the right answers of an exam's quizzes are not nearly all in the same place.

`TrainingContentTest` (app) checks that the daily training finds every exercise and every exam
question of the course, each under a name of its own and with its question in every language.

The parsers and the problem logic have their own tests in `core` (`core/src/test/.../course/`).

## The code

| What | Where |
|---|---|
| reading the files: index, boards, answers, words | `core/.../course/` (`CourseIndexParser`, `LessonParser`, `StepDraft`, `DiagramParser`, `KeyedText`, `LessonTexts`) |
| a problem while it is played: right, wrong, the lesson's reply | `core/.../course/PlayProgress.kt`, `SolutionTree.kt`, `ProblemGoal.kt` |
| the checks on a lesson | `core/.../course/LessonChecks.kt` |
| reading the course from the APK; the learner's progress | `app/.../data/course/` (`CourseRepository`, `ProgressRepository`, `CoursePath` = which lesson is next) |
| the home screen: the course card, "where do you want to start?" | `app/.../feature/home/` |
| the list of lessons, with the exam of the level | `app/.../feature/learn/` |
| a lesson on the screen | `app/.../feature/lesson/` - see below |
| reading an exam file and checking it | `core/.../course/Exam.kt`, `ExamChecks.kt` |
| an exam on the screen, and the level test | `app/.../feature/exam/` - see below |
| the daily training: which exercises it asks, when they come back, the daily goal | `app/.../feature/training/`, `app/.../data/training/`, `core/.../training/` - see [ARCHITECTURE.md](ARCHITECTURE.md) |
| a teaching game against the engine, its review, the mistakes it gives the training | `app/.../feature/play/`, `app/.../data/play/`, `core/.../play/` - see [ARCHITECTURE.md](ARCHITECTURE.md) |
| the texts of these screens (buttons, "Right!") | `res/values*/strings_home.xml`, `strings_learn.xml`, `strings_exam.xml`, `strings_training.xml`, `strings_play.xml` |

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

Inside `feature/exam/` (a question is drawn by the lesson's own parts, so there is little drawing here):

| File | Job |
|---|---|
| `ExamSession.kt` | the rules of a sitting: one try, "I don't know", when it is over. No Android, fully tested |
| `ExamPaper.kt` | what a sitting asks: which questions, how many, what passes; how the level test is put together; picking up an interrupted sitting |
| `ExamOutcome.kt` | the result: score, passed or not, lessons to repeat; for the level test the level found |
| `ExamUi.kt`, `ExamStates.kt`, `ExamUiState.kt` | the question and the result as plain data |
| `ExamViewModel.kt` | loads the exam, waits a moment before the exam's reply to a stone, stores the best result |
| `ExamContent.kt`, `ExamIntroView.kt`, `ExamResultView.kt`, `ExamRepeatList.kt` | the pages of the screen |

The best result per exam is stored with the lesson progress (`data/course/ExamScore.kt`,
`DataStoreProgressRepository.kt`).

## What is in the course now

36 lessons with 277 steps; 120 of the steps are exercises. Four exams with 87 questions, and the
level test made from them. Every level is open from the start.

| Exam | Questions | One sitting asks | Right answers to pass |
|---|---|---|---|
| Beginner | 29 | 15 | 12 |
| Intermediate | 28 | 14 | 12 |
| Expert | 17 | 10 | 8 |
| Pro | 13 | 8 | 7 |

| Level | Chapter | Lessons |
|---|---|---|
| **Beginner** - from the first stone to the first whole game | First steps | The board and the stones · Liberties · Capturing stones · Atari: attack and escape |
| | Stones that work together | Connect and cut · Double atari |
| | Special rules | Forbidden moves · Ko |
| | Life and death | Two eyes |
| | Catching stones | Atari from the right side · The ladder · The net |
| | Your first game | Territory and the end of the game · Your first moves · Ranks and handicap |
| **Intermediate** - shapes and habits that win fights | Living shapes | The vital point · Bigger eye shapes · False eyes |
| | Tactics: tricks that capture | The snapback · Connect and die |
| | Capturing races and seki | Capturing races · Seki · An eye wins the race |
| | Good shape | Good shape · When stones touch |
| | The opening | Opening principles · Your first joseki |
| **Expert** - for club players | The whole board | Thickness · Ko fights |
| | Who is ahead? | Count the game |
| | The middle game | Attack and defence · Invasion and reduction |
| | The endgame | Sente and gote |
| **Pro** - study the way professionals do today | How to study | Study with the engine · A training plan |
| | The modern opening | The early 3-3 invasion |

Ideas for the next lessons, in the order a learner needs them: throw-ins in a capturing race, more
life-and-death shapes (the corner, the second line), more joseki (the 3-4 point, the pincer),
the monkey jump and other endgame moves, and a whole game explained move by move.
