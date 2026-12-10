package com.baduklens.app.data.course

import com.baduklens.core.course.CourseFiles
import com.baduklens.core.course.CourseFormatException
import com.baduklens.core.course.CourseLibrary
import com.baduklens.core.course.CourseNames
import com.baduklens.core.course.CourseOutline
import com.baduklens.core.course.Exam
import com.baduklens.core.course.Lesson
import com.baduklens.core.course.LessonTexts
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The learning course inside the app: its table of contents, its lessons and their words.
 *
 * Reading a file takes a moment, so everything here runs off the main thread. What was read once
 * is kept (see [CourseLibrary]). How the files are written: docs/COURSE.md.
 */
class CourseRepository(files: CourseFiles, private val io: CoroutineDispatcher = Dispatchers.IO) {

    private val library = CourseLibrary(files)

    /** The levels, chapters and lessons in order. */
    suspend fun outline(): CourseOutline = read { library.outline() } ?: CourseOutline(emptyList())

    /** The names of the levels and chapters in [language] ("en", "es", "ko"). */
    suspend fun names(language: String): CourseNames = read { library.names(language) } ?: NO_NAMES

    /** The boards and answers of a lesson; `null` if the course has no lesson with this id. */
    suspend fun lesson(id: String): Lesson? = read { library.lesson(id) }

    /** The words of a lesson in [language], or in English if it is not translated. */
    suspend fun texts(id: String, language: String): LessonTexts? = read { library.texts(id, language) }

    /** The questions of an exam; `null` if the course has no exam with this id. */
    suspend fun exam(id: String): Exam? = read { library.exam(id) }

    /** The words of an exam in [language], or in English if it is not translated. */
    suspend fun examTexts(id: String, language: String): LessonTexts? = read { library.examTexts(id, language) }

    /**
     * A broken file must not stop the app: it is treated like a missing one.
     * (CourseContentTest reads every file of the course, so a broken one does not get into the app.)
     */
    private suspend fun <T> read(block: () -> T?): T? = withContext(io) {
        try {
            block()
        } catch (broken: CourseFormatException) {
            null
        }
    }

    private companion object {
        val NO_NAMES: CourseNames = CourseNames.parse("", "no names")
    }
}
