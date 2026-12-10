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

    private val BLANKS = Regex("\\s+")

    /** @throws CourseFormatException if the text is not a lesson; the message names the line. */
    fun parse(text: String): Lesson {
        var lessonId: String? = null
        val steps = ArrayList<LessonStep>()
        var draft: StepDraft? = null

        text.removePrefix("﻿").lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            fun fail(why: String): Nothing = throw CourseFormatException("lesson ${lessonId ?: "?"}, line ${index + 1}: $why")

            val current = draft
            if (current != null && current.rowsMissing > 0) {
                current.addRow(line)
                return@forEachIndexed
            }
            val words = line.split(BLANKS)
            val word = words.first()
            when {
                word == "lesson" -> lessonId = words.getOrNull(1) ?: fail("the lesson needs a name")
                word in StepDraft.KINDS -> {
                    val lesson = lessonId ?: fail("the file must begin with \"lesson <name>\"")
                    current?.let { steps.add(it.build()) }
                    draft = StepDraft(kind = word, id = words.getOrNull(1) ?: fail("the step needs a name"), lessonId = lesson, line = index + 1)
                }
                current == null -> fail("\"$word\" must come after a step: page, play, quiz or tap")
                else -> current.add(word, words.drop(1), index + 1)
            }
        }
        draft?.let { steps.add(it.build()) }
        val id = lessonId ?: throw CourseFormatException("the file must begin with \"lesson <name>\"")
        if (steps.isEmpty()) throw CourseFormatException("lesson $id has no steps")
        return Lesson(id, steps)
    }
}
