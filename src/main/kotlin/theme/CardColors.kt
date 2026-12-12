package org.ossreviewtoolkit.workbench.theme

import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * Return the colors of a card with the given [elevation]. Material 3 cards do not apply tonal elevation, so use the
 * surface color at the [elevation] as the container color. This lightens elevated cards in the dark theme like in
 * Material 2.
 */
@Composable
fun CardDefaults.elevatedSurfaceColors(
    elevation: Dp,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
): CardColors =
    cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(elevation),
        contentColor = contentColor
    )
