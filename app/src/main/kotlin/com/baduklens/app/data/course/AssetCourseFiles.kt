package com.baduklens.app.data.course

import android.content.res.AssetManager
import com.baduklens.core.course.CourseFiles
import java.io.IOException

/** The course's files as they are packed into the APK, in `assets/course/`. */
internal class AssetCourseFiles(private val assets: AssetManager) : CourseFiles {

    override fun read(path: String): String? = try {
        assets.open("$FOLDER/$path").bufferedReader().use { it.readText() }
    } catch (missing: IOException) {
        null
    }

    private companion object {
        const val FOLDER = "course"
    }
}
