package com.baduklens.app.ui.board

import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone

/**
 * Everything that can be drawn on the board besides the stones.
 * All of it is optional; `BoardDecorations()` gives a plain board with coordinates.
 */
data class BoardDecorations(
    /** The stone that was played last gets a small mark. */
    val lastMove: Point? = null,
    /** The engine's candidate moves, drawn as coloured marks on empty points. */
    val suggestions: List<SuggestionMark> = emptyList(),
    /** A line of play to preview: numbered stones on top of the position. */
    val variation: List<VariationStone> = emptyList(),
    /**
     * Who is expected to own each point: one number per point, row by row from the top-left,
     * from +1.0 (surely Black's) to -1.0 (surely White's). `null` draws no territory.
     */
    val ownership: List<Float>? = null,
    /** Stones that the line of play in [variation] takes off the board. They are drawn faintly. */
    val captured: Set<Point> = emptySet(),
    /** Stones that get a triangle, the way Go books mark "the stones the text is about". */
    val marked: Set<Point> = emptySet(),
    /** Points that get a ring so that the user looks at them (for example stones a photo did not show clearly). */
    val attention: Set<Point> = emptySet(),
    /** Letters on empty points, the way Go books name points: "a", "b" ... Used by the lessons. */
    val letters: Map<Point, String> = emptyMap(),
    /** Letters and numbers around the board. */
    val showCoordinates: Boolean = true,
)

/** A candidate move on the board. */
data class SuggestionMark(
    val point: Point,
    /** A short name, "A" for the best move, "B" for the next ... The list beside the board uses the same names. */
    val label: String,
    /** A second, smaller line (for example "52%"). Drawn only when the board is large enough to read it. */
    val detail: String? = null,
    /** 1.0 = as good as the best move, 0.0 = clearly bad. Sets the colour. */
    val quality: Float = 1f,
    /** The engine's first choice gets a stronger outline. */
    val isBest: Boolean = false,
)

/**
 * One stone of a previewed line of play. [number] is its place in the line, starting at 1.
 * [faint] draws it like a captured stone: it was played, and taken off the board later in the line.
 */
data class VariationStone(val point: Point, val stone: Stone, val number: Int, val faint: Boolean = false)
