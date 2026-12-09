package com.baduklens.app.feature.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baduklens.app.R

/** Version, what runs inside the app, licences, and the engine's log for troubleshooting. */
@Composable
fun AboutScreen(onBack: () -> Unit, viewModel: AboutViewModel = viewModel(factory = AboutViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AboutContent(state, onBack, viewModel::onOpenLicense, viewModel::onCloseLicense, viewModel::onRefreshLog)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutContent(
    state: AboutUiState,
    onBack: () -> Unit,
    onOpenLicense: (License) -> Unit,
    onCloseLicense: () -> Unit,
    onRefreshLog: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                AboutHeader(state.appVersion)
                EngineInfo(state.engine)
                LicenseList(state.licenses, onOpenLicense)
                EngineLog(state.engineLog, onRefreshLog)
            }
        }
    }
    state.openLicense?.let { LicenseDialog(it, onCloseLicense) }
}
