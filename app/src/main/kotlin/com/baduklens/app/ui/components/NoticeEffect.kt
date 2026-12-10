package com.baduklens.app.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Shows [message] at the bottom of the screen when [wanted] becomes `true`, and says so at once
 * with [onShown], so that the view model can put its notice away.
 *
 * The message is not tied to the notice that asked for it: it stays its full time although the
 * notice is gone by then. A newer message takes the place of one that is still on the screen.
 */
@Composable
internal fun NoticeEffect(wanted: Boolean, message: String, host: SnackbarHostState, onShown: () -> Unit) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(wanted) {
        if (wanted) {
            onShown()
            scope.launch {
                host.currentSnackbarData?.dismiss()
                host.showSnackbar(message)
            }
        }
    }
}
