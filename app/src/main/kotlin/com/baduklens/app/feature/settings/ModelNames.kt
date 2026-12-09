package com.baduklens.app.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.baduklens.app.R
import com.baduklens.engine.EngineModel

/**
 * Translated names for the neural networks the app knows by id ("strong", "fast").
 * A network added to models.json under a new id shows the English text from that file.
 */
internal object ModelNames {

    @Composable
    fun title(model: EngineModel): String = when (model.id) {
        "strong" -> stringResource(R.string.model_strong_title)
        "fast" -> stringResource(R.string.model_fast_title)
        else -> model.title
    }

    @Composable
    fun summary(model: EngineModel): String = when (model.id) {
        "strong" -> stringResource(R.string.model_strong_summary)
        "fast" -> stringResource(R.string.model_fast_summary)
        else -> model.summary
    }
}
