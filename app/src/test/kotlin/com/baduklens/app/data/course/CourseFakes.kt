package com.baduklens.app.data.course

import com.baduklens.core.course.CourseFiles
import kotlinx.coroutines.Dispatchers

/** A small course for the tests: two levels, three lessons, English complete and Spanish in part. */
internal object CourseFakes {

    val FILES: Map<String, String> = mapOf(
        "index.txt" to """
            level beginner
            chapter basics
            lesson stones
            lesson capture
            level intermediate
            chapter fighting
            lesson races
        """.trimIndent(),
        "en/names.txt" to """
            level.beginner: Beginner
            level.beginner.about: Start here.
            level.intermediate: Intermediate
            level.intermediate.about: For those who know the rules.
            chapter.basics: Basics
            chapter.fighting: Fighting
        """.trimIndent(),
        "es/names.txt" to """
            level.beginner: Principiante
            level.beginner.about: Empieza aquí.
            level.intermediate: Intermedio
            level.intermediate.about: Para quien conoce las reglas.
            chapter.basics: Lo básico
            chapter.fighting: Lucha
        """.trimIndent(),
        "en/beginner/stones.txt" to "title: Stones\nabout: What a stone is.\n",
        "en/beginner/capture.txt" to "title: Capturing\nabout: How stones are taken.\n",
        "en/intermediate/races.txt" to "title: Races\nabout: Who is faster.\n",
        "es/beginner/stones.txt" to "title: Piedras\nabout: Qué es una piedra.\n",
    )

    /** The course read from [files] (path to text), without leaving the test's thread. */
    fun repository(files: Map<String, String> = FILES): CourseRepository =
        CourseRepository(CourseFiles { path -> files[path] }, Dispatchers.Unconfined)
}
