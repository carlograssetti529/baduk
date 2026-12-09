package com.baduklens.app.feature.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.baduklens.app.R

/**
 * The first step: take a photo of the board, or choose a picture from the gallery.
 * Without the camera permission only the gallery is offered, with a button to ask again.
 */
@Composable
internal fun CaptureView(actions: ScanActions) {
    val context = LocalContext.current
    var cameraAllowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by rememberSaveable { mutableStateOf(false) }
    val askForCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { cameraAllowed = it }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picture ->
        if (picture != null) actions.onPicture(picture)
    }
    val openGallery = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    LaunchedEffect(Unit) {
        if (!cameraAllowed && !asked) {
            asked = true
            askForCamera.launch(Manifest.permission.CAMERA)
        }
    }

    if (cameraAllowed) {
        CameraStep(actions, openGallery)
    } else {
        NoCameraStep(onAllow = { askForCamera.launch(Manifest.permission.CAMERA) }, onGallery = openGallery)
    }
}

@Composable
private fun CameraStep(actions: ScanActions, onGallery: () -> Unit) {
    val context = LocalContext.current
    var unavailable by remember { mutableStateOf(false) }
    val camera = remember { createCamera(context, onUnavailable = { unavailable = true }) }
    var failed by remember { mutableStateOf(false) }
    val hint = when {
        unavailable -> R.string.scan_camera_unavailable
        failed -> R.string.scan_camera_failed
        else -> R.string.scan_hint
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        CameraPreview(camera, Modifier.fillMaxSize())
        Text(
            stringResource(hint),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
        CameraButtons(
            onGallery = onGallery,
            // Without a camera there is nothing to press: only the gallery is offered.
            onShutter = if (unavailable) {
                null
            } else {
                {
                    failed = false
                    camera.takePhoto(context, onSaved = actions.onPicture, onFailed = { failed = true })
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun NoCameraStep(onAllow: () -> Unit, onGallery: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.scan_no_camera_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(stringResource(R.string.scan_no_camera_text), textAlign = TextAlign.Center)
        Button(onClick = onAllow) { Text(stringResource(R.string.scan_allow_camera)) }
        FilledTonalButton(onClick = onGallery) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, Modifier.size(18.dp))
            Text(stringResource(R.string.scan_gallery), Modifier.padding(start = 8.dp))
        }
    }
}
