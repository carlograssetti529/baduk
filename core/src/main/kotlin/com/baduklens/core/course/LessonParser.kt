package com.baduklens.core.course

/**
 * Reads a lesson file (`assets/course/lessons/<level>/<lesson>.lesson`). docs/COURSE.md explains the
 * format with examples; in short:
 *
 *     lesson liberties
 *
 *     page intro               a step - "page", "play", "quiz" or "tap" - and its name
 *     board 9                  the size of the board; the rows of the picture follow
 *       . . . . . . . . .
 *       (eight more rows)
 *     to-play white            who moves first (Black, if this line is missing)
 *
 * The words of a lesson are not in this file: they are in one text file per language.
 * A line that starts with "#" is a comment.
 */
object LessonParser {

    /** @throws CourseFormatException if the text is not a lesson; the message names the line. */
    fun parse(text: String): Lesson {
        val file = StepFileReader.read(text, kind = "lesson")
        file.origins.keys.firstOrNull()?.let {
            throw CourseFormatException("lesson ${file.id}, step \"$it\": \"from\" belongs to a question of an exam")
        }
        return Lesson(file.id, file.steps)
    }
}
