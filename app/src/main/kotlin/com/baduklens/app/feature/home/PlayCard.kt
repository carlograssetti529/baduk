package com.baduklens.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/**
 * The way to the teaching game: a whole game against the engine, which reviews it afterwards.
 * The button says what waits there: a new game, the game the learner left, or the last result.
 */
@Composable
internal fun PlayCard(offer: PlayOffer, actions: HomeActions, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.home_play_title), style = MaterialTheme.typography.titleLarge)
            }
            Text(stringResource(R.string.home_play_text), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = actions.onPlay) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(
                        when (offer) {
                            PlayOffer.NEW -> R.string.home_play_start
                            PlayOffer.CONTINUE -> R.string.home_play_continue
                            PlayOffer.REVIEW -> R.string.home_play_review
                        },
                    ),
                )
            }
        }
    }
}
