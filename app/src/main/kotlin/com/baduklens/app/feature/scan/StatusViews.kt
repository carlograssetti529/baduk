package com.baduklens.app.feature.scan

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** Shown while a picture is opened and read: the picture, dimmed, with a spinner. */
@Composable
internal fun ReadingView(photo: Bitmap?) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (photo != null) {
            val image = remember(photo) { photo.asImageBitmap() }
            Image(image, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, alpha = 0.35f)
        }
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text(stringResource(R.string.scan_reading))
            }
        }
    }
}

/** Shown when the chosen file is not a picture the phone can open. */
@Composable
internal fun UnreadableView(actions: ScanActions) {
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Text(stringResource(R.string.scan_unreadable), textAlign = TextAlign.Center)
        Button(onClick = actions.onRetake) { Text(stringResource(R.string.scan_try_another)) }
    }
}
