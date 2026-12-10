package com.baduklens.app.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import java.util.Locale

/**
 * The language of the course's texts that goes with the texts on the screen: "en", "es" or "ko".
 * It is the name of the folder in `assets/course/` the lessons' words are read from.
 */
@Composable
@ReadOnlyComposable
internal fun courseLanguage(): String = Locale.forLanguageTag(stringResource(R.string.language_tag)).language
