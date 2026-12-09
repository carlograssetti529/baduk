package com.baduklens.app.feature.scan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.baduklens.app.R
import com.baduklens.vision.ImagePoint

/** How near to a corner handle a drag must start to take hold of it. */
private val GRAB_DISTANCE = 44.dp

/**
 * The photo with what was read drawn over it: the grid between the four corners, and a mark on
 * every stone. The corners are handles - drag one and the grid follows.
 *
 * It keeps the photo's own shape and takes the biggest size of that shape that the place it is put
 * in allows. Put it in a box of a known size; do not force a width AND a height on it.
 */
@Composable
internal fun PhotoWithGrid(review: BoardReview, onCornerMoved: (Int, ImagePoint) -> Unit, modifier: Modifier = Modifier) {
    val photo = review.photo
    val image = remember(photo) { photo.asImageBitmap() }
    val currentCorners by rememberUpdatedState(review.corners)
    val currentOnMoved by rememberUpdatedState(onCornerMoved)

    Box(modifier.aspectRatio(photo.width.toFloat() / photo.height)) {
        Image(image, stringResource(R.string.scan_photo_description), Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(photo) {
                    val viewPerPhoto = size.width.toFloat() / photo.width
                    var held = -1                 // which corner the finger holds, -1 for none
                    var position = Offset.Zero    // where that corner is, in the photo's pixels
                    detectDragGestures(
                        onDragStart = { touch ->
                            val corners = currentCorners.toList()
                            val nearest = corners.indices.minBy { (Offset(corners[it].x, corners[it].y) * viewPerPhoto - touch).getDistance() }
                            val distance = (Offset(corners[nearest].x, corners[nearest].y) * viewPerPhoto - touch).getDistance()
                            held = if (distance <= GRAB_DISTANCE.toPx()) nearest else -1
                            if (held >= 0) position = Offset(corners[held].x, corners[held].y)
                        },
                        onDrag = { change, amount ->
                            if (held >= 0) {
                                change.consume()
                                position += amount / viewPerPhoto
                                currentOnMoved(held, ImagePoint(position.x, position.y))
                            }
                        },
                        onDragEnd = { held = -1 },
                        onDragCancel = { held = -1 },
                    )
                },
        ) {
            drawGridOverlay(review, viewPerPhoto = size.width / photo.width)
        }
    }
}
