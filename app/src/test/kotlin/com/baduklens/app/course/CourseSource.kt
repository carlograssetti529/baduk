package com.baduklens.app.course

import com.baduklens.app.data.AppLanguage
import com.baduklens.core.course.CourseLibrary
import java.io.File
import java.util.Locale

/** The course as it is in the source folder, for the tests that check its content. */
internal object CourseSource {

    /** Unit tests run in the module's folder. */
    val folder = File("src/main/assets/course")

    /** The course speaks the languages of the app: "en", "es", "ko". */
    val languages: List<String> = AppLanguage.entries.mapNotNull { it.tag }.map { Locale.forLanguageTag(it).language }

    fun library(): CourseLibrary = CourseLibrary { path -> File(folder, path).takeIf { it.isFile }?.readText() }

    fun has(path: String): Boolean = File(folder, path).isFile
}
