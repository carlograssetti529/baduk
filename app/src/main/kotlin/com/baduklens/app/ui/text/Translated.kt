package com.baduklens.app.ui.text

/**
 * A short text that comes with its translations - for texts that are not string resources, like
 * the lines of `assets/licenses/index.json`. [others] is keyed by language code ("es", "ko").
 */
data class Translated(val english: String, val others: Map<String, String> = emptyMap()) {

    /** The text in the language with this code, or in English if there is no such translation. */
    fun inLanguage(code: String): String = others[code] ?: english
}
