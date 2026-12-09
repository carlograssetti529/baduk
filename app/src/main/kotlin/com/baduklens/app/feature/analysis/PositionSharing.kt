package com.baduklens.app.feature.analysis

import android.content.Context
import android.content.Intent
import com.baduklens.app.R
import com.baduklens.core.sgf.Sgf

/** Sends the position to another app as SGF text - the file format every Go program reads. */
internal object PositionSharing {

    fun share(context: Context, state: AnalysisUiState) {
        val sgf = Sgf.write(state.position, state.settings.gameSettings, comment = context.getString(R.string.app_name))
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, sgf)
        context.startActivity(Intent.createChooser(send, context.getString(R.string.analysis_share)))
    }
}
