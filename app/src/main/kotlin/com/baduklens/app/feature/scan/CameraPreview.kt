package com.baduklens.app.feature.scan

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File

/** The live picture of the camera. Pinch to zoom and tap to focus work out of the box. */
@Composable
internal fun CameraPreview(camera: LifecycleCameraController, modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(camera, lifecycleOwner) {
        camera.bindToLifecycle(lifecycleOwner)
        onDispose { camera.unbind() }
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PreviewView(context).apply {
                scaleType = PreviewView.ScaleType.FIT_CENTER // show everything the photo will contain
                controller = camera
            }
        },
    )
}

private const val TAG = "BadukLens"

/**
 * Creates the camera for the scan screen: photos only, as sharp as the phone can make them.
 * [onUnavailable] is called if the device has no camera that can be started (some tablets and emulators).
 */
internal fun createCamera(context: Context, onUnavailable: () -> Unit): LifecycleCameraController =
    LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
        // This runs when starting the camera is over - also when it FAILED. Asking about cameras
        // after a failed start throws an exception, so that case is caught here (it once crashed the app).
        initializationFuture.addListener(
            {
                try {
                    // Tablets and emulators may have no camera on the back; use the front one then.
                    when {
                        hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> Unit
                        hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> onUnavailable()
                    }
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "The camera could not be started", e)
                    onUnavailable()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

/**
 * Takes a photo into a file in the app's cache (replacing the one from last time) and reports
 * where it is. [onFailed] is called if the camera could not take or save it.
 */
internal fun LifecycleCameraController.takePhoto(context: Context, onSaved: (Uri) -> Unit, onFailed: () -> Unit) {
    val file = File(context.cacheDir, "board-photo.jpg")
    try {
        takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) = onSaved(Uri.fromFile(file))
                override fun onError(exception: ImageCaptureException) = onFailed()
            },
        )
    } catch (e: IllegalStateException) {
        // The camera is not ready yet (the button was pressed very early), or it could not be started.
        Log.w(TAG, "No photo: the camera is not ready", e)
        onFailed()
    }
}
