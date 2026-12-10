package com.baduklens.app.feature.analysis

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.app.ui.components.BrandMark

/** The bar at the top: the way back, logo, name, share and settings. [slim] saves height when the phone lies on its side. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnalysisTopBar(actions: AnalysisActions, slim: Boolean) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = if (slim) 28.dp else 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            }
        },
        navigationIcon = { BarButton(Icons.AutoMirrored.Filled.ArrowBack, R.string.back, actions.onBack) },
        actions = {
            BarButton(Icons.Filled.Share, R.string.analysis_share, actions.onShare)
            BarButton(Icons.Filled.Settings, R.string.analysis_settings, actions.onSettings)
        },
        expandedHeight = if (slim) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
    )
}

/** Upright phones: undo, pass and edit at the bottom, with the big "scan" button. */
@Composable
internal fun AnalysisBottomBar(state: AnalysisUiState, actions: AnalysisActions) {
    BottomAppBar(
        actions = { MoveButtons(state, actions) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = actions.onScan,
                icon = { Icon(Icons.Filled.PhotoCamera, contentDescription = null) },
                text = { Text(stringResource(R.string.analysis_scan)) },
            )
        },
    )
}

/** Phones on their side: the same actions as a row above the advice. */
@Composable
internal fun BoardActionsRow(state: AnalysisUiState, actions: AnalysisActions) {
    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = actions.onScan) {
            Icon(Icons.Filled.PhotoCamera, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.analysis_scan))
        }
        Spacer(Modifier.width(8.dp))
        MoveButtons(state, actions)
    }
}

@Composable
private fun MoveButtons(state: AnalysisUiState, actions: AnalysisActions) {
    BarButton(Icons.AutoMirrored.Filled.Undo, R.string.analysis_undo, actions.onUndo, enabled = state.record.canUndo && !state.isEditing)
    BarButton(Icons.Filled.SkipNext, R.string.analysis_pass, actions.onPass, enabled = !state.isEditing)
    if (state.isEditing) {
        BarButton(Icons.Filled.Check, R.string.edit_done, onClick = { actions.onEditTool(null) })
    } else {
        BarButton(Icons.Filled.Edit, R.string.analysis_edit, onClick = { actions.onEditTool(EditTool.BLACK) })
    }
}

@Composable
private fun BarButton(icon: ImageVector, description: Int, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(icon, contentDescription = stringResource(description))
    }
}
