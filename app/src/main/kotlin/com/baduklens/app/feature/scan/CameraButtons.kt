package com.baduklens.app.feature.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/** How dark the strip behind the buttons is, so that they can be seen over any camera picture. */
private const val STRIP_DARKNESS = 0.4f

/**
 * The buttons under the camera picture: the shutter exactly in the middle, the gallery to its left.
 * The row has three parts - gallery, shutter, nothing - and the two outer parts are equally wide.
 * Without [onShutter] (the device has no camera that works) only the gallery button is shown.
 */
@Composable
internal fun CameraButtons(onGallery: () -> Unit, onShutter: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(Color.Black.copy(alpha = STRIP_DARKNESS)).padding(horizontal = 12.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (onShutter == null) {
            GalleryButton(onGallery)
        } else {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { GalleryButton(onGallery) }
            LargeFloatingActionButton(onClick = onShutter) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = stringResource(R.string.scan_take_photo), Modifier.size(36.dp))
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

/** A round button with its name under it. */
@Composable
private fun GalleryButton(onClick: () -> Unit) {
    val name = stringResource(R.string.scan_gallery)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = name)
        }
        // A screen reader already says the name for the button above; it need not say it twice.
        Text(
            name,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { },
        )
    }
}
