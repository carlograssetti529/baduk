package com.baduklens.app.feature.scan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.R

/**
 * Camera, gallery, and checking what was read from the photo.
 * [onFinished] is called when the user has accepted a position; it is then on the board.
 */
@Composable
fun ScanScreen(
    onFinished: () -> Unit,
    onBack: () -> Unit,
    viewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onFinished, onBack) {
        ScanActions(
            onBack = onBack,
            onPicture = viewModel::onPicture,
            onCornerMoved = viewModel::onCornerMoved,
            onStoneTap = viewModel::onStoneTap,
            onToPlay = viewModel::onToPlay,
            onReadAgain = viewModel::onReadAgain,
            onRetake = viewModel::onRetake,
            onAccept = { if (viewModel.onAccept()) onFinished() },
        )
    }
    ScanContent(state, actions)
}

/** The scan screen drawn from [state]: one view per step. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanContent(state: ScanUiState, actions: ScanActions) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                expandedHeight = 48.dp,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                ScanUiState.Capture -> CaptureView(actions)
                is ScanUiState.Reading -> ReadingView(state.photo)
                ScanUiState.Unreadable -> UnreadableView(actions)
                is ScanUiState.Review -> ReviewView(state.review, actions)
            }
        }
    }
}
