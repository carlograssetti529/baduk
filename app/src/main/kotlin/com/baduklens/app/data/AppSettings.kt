package com.baduklens.app.data

import com.baduklens.core.model.GameSettings
import com.baduklens.core.model.RuleSet

/**
 * Everything the user can change on the Settings screen. Saved by [SettingsRepository].
 *
 * To add a setting: add a field with its default here, a key in `SettingsKeys.kt`,
 * and a control on the Settings screen.
 */
data class AppSettings(
    /** The rules the engine judges positions by. */
    val rules: RuleSet = RuleSet.KOREAN,
    /** Compensation points for White. */
    val komi: Double = RuleSet.KOREAN.defaultKomi,
    /** Id of the neural network to use (see `models.json` in :engine). `null` = the app's default network. */
    val modelId: String? = null,
    /** Playouts per analysis. `null` = the number recommended for the chosen network. */
    val maxVisits: Int? = null,
    /** CPU threads used by the search. 0 = chosen automatically from the phone's CPU. */
    val searchThreads: Int = 0,
    /** How many candidate moves are marked on the board. */
    val suggestionCount: Int = 5,
    /** Shade the board with the territory each side is expected to get. */
    val showOwnership: Boolean = true,
    /** Show the letters and numbers around the board. */
    val showCoordinates: Boolean = true,
    /** The language of the app's texts. */
    val language: AppLanguage = AppLanguage.SYSTEM,
) {
    /** The rules and komi in the form the engine request wants. */
    val gameSettings: GameSettings
        get() = GameSettings(rules, komi)

    companion object {
        /** The playout counts offered on the Settings screen. */
        val VISIT_CHOICES: List<Int> = listOf(25, 50, 100, 200, 400, 800, 1600, 3200)
        const val MAX_SUGGESTIONS = 10
        const val MAX_SEARCH_THREADS = 8
        const val MIN_KOMI = -20.0
        const val MAX_KOMI = 20.0
    }
}
