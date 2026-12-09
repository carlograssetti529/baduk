package com.baduklens.core.model

/**
 * The rule sets the app offers. [kataGoName] is the name KataGo understands in a query's "rules" field.
 * [defaultKomi] is the usual compensation for White on a 19x19 board under those rules.
 */
enum class RuleSet(val kataGoName: String, val defaultKomi: Double) {
    KOREAN("korean", 6.5),
    JAPANESE("japanese", 6.5),
    CHINESE("chinese", 7.5),
    AGA("aga", 7.5),
    NEW_ZEALAND("new-zealand", 7.0),
    TROMP_TAYLOR("tromp-taylor", 7.5),
}

/** The rules a position is judged by. */
data class GameSettings(
    val rules: RuleSet = RuleSet.KOREAN,
    val komi: Double = rules.defaultKomi,
)
