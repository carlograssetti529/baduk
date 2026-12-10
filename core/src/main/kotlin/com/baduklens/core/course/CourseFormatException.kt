package com.baduklens.core.course

/**
 * A file of the course is not written the way its format asks for (see docs/COURSE.md).
 * The message names the file and the line, so that the author finds the place.
 */
class CourseFormatException(message: String) : Exception(message)
