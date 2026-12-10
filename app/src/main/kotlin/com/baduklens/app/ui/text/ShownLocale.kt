package com.baduklens.app.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import java.util.Locale

/**
 * The locale of what is on the screen: used to write numbers ([Formats]) and to pick the texts
 * that are not string resources (the list of licences).
 */
@Composable
@ReadOnlyComposable
internal fun shownLocale(): Locale {
    val window = LocalConfiguration.current.locales
    return ShownLocale.of(textsTag = stringResource(R.string.language_tag), window = List(window.size()) { window[it] })
}

internal object ShownLocale {

    /**
     * [textsTag] is the language of the texts Android picked (`language_tag` in every `strings.xml`).
     * [window] are the languages of the window, the preferred one first: the phone's, or the one
     * chosen in the settings.
     *
     * The first of them that is the language of the texts is used, because it also knows the
     * country: "52.3%" in Mexico, "52,3 %" in Spain. If none is - a French phone is shown the
     * English texts - the numbers are written the way of the texts.
     */
    fun of(textsTag: String, window: List<Locale>): Locale {
        val texts = Locale.forLanguageTag(textsTag)
        return window.firstOrNull { it.language == texts.language } ?: texts
    }
}
