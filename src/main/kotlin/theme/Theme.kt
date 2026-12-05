package org.ossreviewtoolkit.workbench.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp

import org.ossreviewtoolkit.workbench.model.WorkbenchTheme

private const val LIGHT_LUMINANCE_THRESHOLD = 0.5f

// The surface containers use the surface color, and the surface tint is white, so that elevated surfaces look like in
// Material 2: they are lightened in the dark theme and keep their color in the light theme.
private val DarkColorScheme = darkColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = DarkBlue,
    onPrimaryContainer = Color.White,
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = DarkTeal,
    onSecondaryContainer = Color.White,
    tertiary = Teal,
    onTertiary = Color.White,
    tertiaryContainer = DarkTeal,
    onTertiaryContainer = Color.White,
    background = Gray,
    onBackground = Color.White,
    surface = DarkGray,
    onSurface = Color.White,
    surfaceVariant = Gray,
    onSurfaceVariant = SilverGray,
    surfaceTint = Color.White,
    surfaceBright = Gray,
    surfaceDim = DarkGray,
    surfaceContainerLowest = DarkGray,
    surfaceContainerLow = DarkGray,
    surfaceContainer = DarkGray,
    surfaceContainerHigh = DarkGray,
    surfaceContainerHighest = DarkGray,
    outline = LightGray,
    outlineVariant = CharcoalGray,
    error = Red,
    onError = Color.White,
    errorContainer = Red,
    onErrorContainer = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightBlue,
    onPrimary = Color.White,
    primaryContainer = Blue,
    onPrimaryContainer = Color.White,
    secondary = LightTeal,
    onSecondary = Color.White,
    secondaryContainer = Teal,
    onSecondaryContainer = Color.Black,
    tertiary = LightTeal,
    onTertiary = Color.White,
    tertiaryContainer = Teal,
    onTertiaryContainer = Color.Black,
    background = VeryLightGray,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = VeryLightGray,
    onSurfaceVariant = MediumGray,
    surfaceTint = Color.White,
    surfaceBright = Color.White,
    surfaceDim = VeryLightGray,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = LightGray,
    outlineVariant = PaleGray,
    error = Red,
    onError = Color.White,
    errorContainer = Red,
    onErrorContainer = Color.White
)

@Composable
fun OrtWorkbenchTheme(theme: WorkbenchTheme, content: @Composable () -> Unit) {
    val isDark = theme == WorkbenchTheme.DARK || (theme == WorkbenchTheme.AUTO && isSystemInDarkTheme())

    MaterialTheme(
        colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = Shapes
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            Material2Bridge(isDark, content)
        }
    }
}

/**
 * Return whether this is a light color scheme, judged by the luminance of its background color.
 */
fun ColorScheme.isLight() = background.luminance() > LIGHT_LUMINANCE_THRESHOLD
