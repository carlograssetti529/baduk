package com.baduklens.app.ui.text

import com.baduklens.app.R
import com.baduklens.engine.EngineFailure

/**
 * What went wrong with the engine, as a sentence in the user's language (a string resource).
 * The engine's own words - `EngineState.Failed.detail` - are technical and always English;
 * the screens show them after this sentence, in small print.
 */
internal fun EngineFailure.sentence(): Int = when (this) {
    EngineFailure.FILES -> R.string.engine_failure_files
    EngineFailure.NATIVE_LIBRARY -> R.string.engine_failure_library
    EngineFailure.START -> R.string.engine_failure_start
    EngineFailure.STOPPED -> R.string.engine_failure_stopped
    EngineFailure.NOT_RUNNING -> R.string.engine_failure_not_running
    EngineFailure.REQUEST -> R.string.engine_failure_request
}
