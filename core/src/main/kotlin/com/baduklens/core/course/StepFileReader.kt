package com.baduklens.core.course

/** A file of steps as it was read: a lesson or an exam. */
internal class StepFile(
    val id: String,
    /** The numbers written before the first step, such as "ask 15" in an exam. */
    val numbers: Map<String, Int>,
    val steps: List<LessonStep>,
    /** For the steps that say so: the lesson they come from ("from liberties"). */
    val origins: Map<String, String>,
)

/**
 * Reads the files that are made of steps: lessons ([LessonParser]) and exams ([ExamParser]).
 * Both are written the same way - a first line with the kind of file and its name, then step
 * after step. A line that starts with "#" is a comment.
 */
internal object StepFileReader {

    private val BLANKS = Regex("\\s+")

    /**
     * @param kind the first word of the file: "lesson" or "exam".
     * @param numbers the words that may stand before the first step, each followed by one number.
     * @throws CourseFormatException if the text is not such a file; the message names the line.
     */
    fun read(text: String, kind: String, numbers: Set<String> = emptySet()): StepFile {
        var id: String? = null
        val settings = LinkedHashMap<String, Int>()
        val steps = ArrayList<LessonStep>()
        val origins = LinkedHashMap<String, String>()
        var draft: StepDraft? = null
        fun finish(done: StepDraft) {
            val step = done.build()
            steps.add(step)
            done.origin?.let { origins[step.id] = it }
        }

        text.removePrefix("﻿").lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            fun fail(why: String): Nothing = throw CourseFormatException("$kind ${id ?: "?"}, line ${index + 1}: $why")

            val current = draft
            if (current != null && current.rowsMissing > 0) {
                current.addRow(line)
                return@forEachIndexed
            }
            val words = line.split(BLANKS)
            val word = words.first()
            when {
                word == kind -> id = words.getOrNull(1) ?: fail("the $kind needs a name")
                word in StepDraft.KINDS -> {
                    val name = id ?: fail("the file must begin with \"$kind <name>\"")
                    current?.let(::finish)
                    draft = StepDraft(kind = word, id = words.getOrNull(1) ?: fail("the step needs a name"), owner = "$kind $name", line = index + 1)
                }
                current == null && word in numbers ->
                    settings[word] = words.getOrNull(1)?.toIntOrNull()?.takeIf { words.size == 2 } ?: fail("\"$word\" needs one number")
                current == null -> fail("\"$word\" must come after a step: page, play, quiz or tap")
                else -> current.add(word, words.drop(1), index + 1)
            }
        }
        draft?.let(::finish)
        val name = id ?: throw CourseFormatException("the file must begin with \"$kind <name>\"")
        if (steps.isEmpty()) throw CourseFormatException("$kind $name has no steps")
        return StepFile(name, settings, steps, origins)
    }
}
