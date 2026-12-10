package com.baduklens.core.course

import java.util.concurrent.ConcurrentHashMap

/** Where the files of the course are read from: the app's assets, or a folder in the tests. */
fun interface CourseFiles {
    /** The text of the file at [path], such as "index.txt" or "es/names.txt"; `null` if there is no such file. */
    fun read(path: String): String?
}

/**
 * The course as the app uses it: the table of contents, the lessons and their words.
 *
 *     index.txt                           the levels, chapters and lessons in order
 *     lessons/<level>/<lesson>.lesson     the boards and answers of a lesson (no words)
 *     <language>/names.txt                the names of the levels and chapters
 *     <language>/<level>/<lesson>.txt     the words of a lesson
 *     exams/<exam>.exam                   the questions of an exam (no words)
 *     <language>/exams/<exam>.txt         the words of an exam
 *
 * What was read once is kept. A text that is missing in a language is taken from English.
 */
class CourseLibrary(private val files: CourseFiles) {

    private val outline: CourseOutline by lazy {
        CourseIndexParser.parse(files.read(INDEX) ?: throw CourseFormatException("the course has no $INDEX"))
    }
    private val lessons = ConcurrentHashMap<String, Lesson>()
    private val texts = ConcurrentHashMap<String, LessonTexts>()
    private val names = ConcurrentHashMap<String, CourseNames>()
    private val exams = ConcurrentHashMap<String, Exam>()

    /** @throws CourseFormatException if the table of contents is missing or broken. */
    fun outline(): CourseOutline = outline

    /** The lesson called [id]; `null` if the course has no such lesson. */
    fun lesson(id: String): Lesson? {
        lessons[id]?.let { return it }
        val path = lessonPath(outline.levelOf(id) ?: return null, id)
        val lesson = LessonParser.parse(files.read(path) ?: return null)
        if (lesson.id != id) throw CourseFormatException("$path is the lesson \"${lesson.id}\", not \"$id\"")
        return lesson.also { lessons[id] = it }
    }

    /** The words of lesson [id] in [language] ("en", "es", "ko"); in English if that language does not have them. */
    fun texts(id: String, language: String): LessonTexts? {
        val key = "$language/$id"
        texts[key]?.let { return it }
        val level = outline.levelOf(id) ?: return null
        val path = sequenceOf(language, FALLBACK).map { textsPath(it, level, id) }.firstOrNull { files.read(it) != null } ?: return null
        return LessonTexts.parse(files.read(path).orEmpty(), path).also { texts[key] = it }
    }

    /** The exam called [id]; `null` if the course has no such exam. */
    fun exam(id: String): Exam? {
        exams[id]?.let { return it }
        if (id !in outline.examIds) return null
        val path = examPath(id)
        val exam = ExamParser.parse(files.read(path) ?: return null)
        if (exam.id != id) throw CourseFormatException("$path is the exam \"${exam.id}\", not \"$id\"")
        return exam.also { exams[id] = it }
    }

    /** The words of exam [id] in [language]; in English if that language does not have them. */
    fun examTexts(id: String, language: String): LessonTexts? {
        val key = "$language/exams/$id"
        texts[key]?.let { return it }
        if (id !in outline.examIds) return null
        val path = sequenceOf(language, FALLBACK).map { examTextsPath(it, id) }.firstOrNull { files.read(it) != null } ?: return null
        return LessonTexts.parse(files.read(path).orEmpty(), path).also { texts[key] = it }
    }

    /** The names of the levels and chapters in [language]; in English if that language does not have them. */
    fun names(language: String): CourseNames {
        names[language]?.let { return it }
        val path = sequenceOf(language, FALLBACK).map(::namesPath).firstOrNull { files.read(it) != null }
            ?: throw CourseFormatException("the course has no ${namesPath(FALLBACK)}")
        return CourseNames.parse(files.read(path).orEmpty(), path).also { names[language] = it }
    }

    companion object {
        const val INDEX = "index.txt"

        /** The language every text exists in. */
        const val FALLBACK = "en"

        fun lessonPath(level: CourseLevel, id: String): String = "lessons/${level.id}/$id.lesson"

        fun textsPath(language: String, level: CourseLevel, id: String): String = "$language/${level.id}/$id.txt"

        fun namesPath(language: String): String = "$language/names.txt"

        fun examPath(id: String): String = "exams/$id.exam"

        fun examTextsPath(language: String, id: String): String = "$language/exams/$id.txt"
    }
}
