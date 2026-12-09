package com.baduklens.core

import com.baduklens.core.model.Board
import com.baduklens.core.model.Position
import com.baduklens.core.model.Stone

/** A board from text rows, top row first: '.' empty, 'B' black, 'W' white. */
fun boardOf(vararg rows: String): Board = Board.fromRows(rows.toList())

/** A position from text rows with [toPlay] to move. */
fun positionOf(toPlay: Stone, vararg rows: String): Position = Position(boardOf(*rows), toPlay)

/** The text of a file under src/test/resources. */
fun resourceText(path: String): String =
    checkNotNull(object {}.javaClass.getResource(path)) { "Test resource $path is missing" }.readText()

/** The non-empty lines of a file under src/test/resources. */
fun resourceLines(path: String): List<String> = resourceText(path).lines().filter { it.isNotBlank() }
