package com.baduklens.core.course

/**
 * Reads the course's table of contents (`assets/course/index.txt`):
 *
 *     level beginner
 *     chapter first-steps
 *     lesson the-board
 *     lesson liberties
 *     exam beginner-exam
 *
 * One entry per line, in the order the learner meets them; a level has at most one exam.
 * A line that starts with "#" is a comment.
 */
object CourseIndexParser {

    private val BLANKS = Regex("\\s+")

    /** @throws CourseFormatException if the text is not a table of contents. */
    fun parse(text: String): CourseOutline {
        val levels = LinkedHashMap<CourseLevel, LinkedHashMap<String, MutableList<String>>>()
        var chapters: LinkedHashMap<String, MutableList<String>>? = null
        var lessons: MutableList<String>? = null
        val lessonsSeen = HashSet<String>()
        val exams = LinkedHashMap<CourseLevel, String>()
        var levelNow: CourseLevel? = null

        text.removePrefix("﻿").lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            fun fail(why: String): Nothing = throw CourseFormatException("index, line ${index + 1}: $why")

            val words = line.split(BLANKS)
            if (words.size != 2) fail("expected two words, such as \"lesson liberties\"")
            val (kind, name) = words
            when (kind) {
                "level" -> {
                    val level = CourseLevel.withId(name) ?: fail("there is no level \"$name\"")
                    if (level in levels) fail("level \"$name\" is listed twice")
                    chapters = LinkedHashMap<String, MutableList<String>>().also { levels[level] = it }
                    lessons = null
                    levelNow = level
                }
                "chapter" -> {
                    val ofLevel = chapters ?: fail("a chapter needs a level before it")
                    if (levels.values.any { name in it }) fail("chapter \"$name\" is listed twice")
                    lessons = ArrayList<String>().also { ofLevel[name] = it }
                }
                "lesson" -> {
                    val ofChapter = lessons ?: fail("a lesson needs a chapter before it")
                    if (!lessonsSeen.add(name)) fail("lesson \"$name\" is listed twice")
                    ofChapter.add(name)
                }
                "exam" -> {
                    val ofLevel = levelNow ?: fail("an exam needs a level before it")
                    if (name in exams.values) fail("exam \"$name\" is listed twice")
                    if (exams.put(ofLevel, name) != null) fail("level \"${ofLevel.id}\" has two exams")
                }
                else -> fail("unknown word \"$kind\"; expected level, chapter, lesson or exam")
            }
        }
        return CourseOutline(
            levels.map { (level, itsChapters) ->
                LevelOutline(level, itsChapters.map { (id, itsLessons) -> ChapterOutline(id, itsLessons.toList()) }, exams[level])
            },
        )
    }
}
