package com.baduklens.core.course

/** The four levels of the course, easiest first. [id] is the name used in files and folders. */
enum class CourseLevel(val id: String) {
    BEGINNER("beginner"),
    INTERMEDIATE("intermediate"),
    EXPERT("expert"),
    PRO("pro"),
    ;

    companion object {
        fun withId(id: String): CourseLevel? = entries.firstOrNull { it.id == id }
    }
}

/** The table of contents of the course: its levels, their chapters, and the lessons in order. */
data class CourseOutline(val levels: List<LevelOutline>) {

    /** Every lesson of the course, in the order the lessons are meant to be taken. */
    val lessonIds: List<String> = levels.flatMap { it.lessonIds }

    /** The exams of the course, easiest level first. */
    val examIds: List<String> = levels.mapNotNull { it.exam }

    fun level(level: CourseLevel): LevelOutline? = levels.firstOrNull { it.level == level }

    fun levelOf(lessonId: String): CourseLevel? = levels.firstOrNull { lessonId in it.lessonIds }?.level

    /** The level whose exam is called [examId]. */
    fun levelOfExam(examId: String): CourseLevel? = levels.firstOrNull { it.exam == examId }?.level

    /** The lesson that follows [lessonId]; `null` after the last lesson, and for a lesson the course does not have. */
    fun after(lessonId: String): String? {
        val place = lessonIds.indexOf(lessonId)
        return if (place < 0) null else lessonIds.getOrNull(place + 1)
    }
}

/** [exam] is the test at the end of the level; `null` if the level has none. */
data class LevelOutline(val level: CourseLevel, val chapters: List<ChapterOutline>, val exam: String? = null) {
    val lessonIds: List<String> = chapters.flatMap { it.lessons }
}

/** A group of lessons about one subject. [id] is the name its title is filed under in the texts. */
data class ChapterOutline(val id: String, val lessons: List<String>)
