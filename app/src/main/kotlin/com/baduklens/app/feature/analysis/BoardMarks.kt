package com.baduklens.app.feature.analysis

import com.baduklens.app.ui.board.BoardDecorations
import com.baduklens.app.ui.board.SuggestionMark
import com.baduklens.app.ui.board.VariationStone
import com.baduklens.core.model.Stone
import kotlin.math.roundToInt

/** Decides what is drawn on the board besides the stones, for a given screen state. */
internal object BoardMarks {

    fun of(state: AnalysisUiState): BoardDecorations {
        val previewed = state.previewed?.let { state.candidates.getOrNull(it) }
        val showAdvice = previewed == null && !state.isEditing
        val line = previewed?.let { variationOf(it, state.position.toPlay) }.orEmpty()
        return BoardDecorations(
            lastMove = state.record.lastMove.takeIf { previewed == null },
            suggestions = if (showAdvice) state.candidates.mapNotNull(::markOf) else emptyList(),
            variation = line,
            captured = CapturedStones.during(line, state.position.board),
            ownership = state.result?.ownership?.takeIf { state.settings.showOwnership && showAdvice },
            showCoordinates = state.settings.showCoordinates,
        )
    }

    /** A pass has no place on the board, so it gets no mark. */
    private fun markOf(candidate: CandidateMove): SuggestionMark? =
        candidate.move?.let { point ->
            SuggestionMark(
                point = point,
                label = candidate.label,
                detail = "${(candidate.winrate * 100).roundToInt()}%",
                quality = candidate.quality,
                isBest = candidate.label == "A",
            )
        }

    /** The players take turns, starting with the one to move; a pass uses up a turn but puts no stone down. */
    private fun variationOf(candidate: CandidateMove, first: Stone): List<VariationStone> =
        candidate.variation.mapIndexedNotNull { index, point ->
            point?.let { VariationStone(it, if (index % 2 == 0) first else first.opponent, number = index + 1) }
        }
}
