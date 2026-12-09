package com.baduklens.app.feature.scan

import android.net.Uri
import com.baduklens.core.model.Point
import com.baduklens.core.model.Stone
import com.baduklens.vision.ImagePoint

/** Everything the user can do on the scan screen. */
class ScanActions(
    val onBack: () -> Unit = {},
    /** A picture was taken or chosen. */
    val onPicture: (Uri) -> Unit = {},
    /** Corner number (0 = top-left, then clockwise) was dragged to a place in the photo. */
    val onCornerMoved: (Int, ImagePoint) -> Unit = { _, _ -> },
    val onStoneTap: (Point) -> Unit = {},
    val onToPlay: (Stone) -> Unit = {},
    /** Read the stones again for a board with this many lines. */
    val onReadAgain: (Int) -> Unit = {},
    val onRetake: () -> Unit = {},
    val onAccept: () -> Unit = {},
)
