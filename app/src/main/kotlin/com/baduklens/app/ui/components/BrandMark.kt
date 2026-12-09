package com.baduklens.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.baduklens.app.R

/**
 * The app's logo as a rounded square of [size], drawn from the same two layers as the launcher icon
 * (`res/drawable/ic_launcher_background.xml` and `ic_launcher_foreground.xml`).
 */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    // The layers are 108 units wide and the launcher shows their middle 72: draw them larger and clip.
    val layerSize = size * (108f / 72f)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(percent = 23)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, Modifier.requiredSize(layerSize))
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.requiredSize(layerSize))
    }
}
