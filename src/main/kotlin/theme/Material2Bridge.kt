package org.ossreviewtoolkit.workbench.theme

import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.LocalContentColor as Material2LocalContentColor
import androidx.compose.material.LocalMinimumInteractiveComponentEnforcement
import androidx.compose.material.MaterialTheme as Material2Theme
import androidx.compose.material.Shapes as Material2Shapes
import androidx.compose.material.Typography as Material2Typography
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.material3.LocalContentColor as Material3LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Provide a Material 2 theme derived from the current Material 3 theme, so that the UI can be migrated to Material 3
 * one composable at a time. Both content colors are initialized with the color for content on the background, so that
 * content of either library has the right color, even if the surface around it uses the other library.
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
internal fun Material2Bridge(isDark: Boolean, content: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shapes = MaterialTheme.shapes

    val colors = if (isDark) {
        darkColors(
            primary = colorScheme.primary,
            primaryVariant = colorScheme.primaryContainer,
            secondary = colorScheme.secondary,
            secondaryVariant = colorScheme.secondaryContainer,
            background = colorScheme.background,
            surface = colorScheme.surface,
            error = colorScheme.error,
            onPrimary = colorScheme.onPrimary,
            onSecondary = colorScheme.onSecondary,
            onBackground = colorScheme.onBackground,
            onSurface = colorScheme.onSurface,
            onError = colorScheme.onError
        )
    } else {
        lightColors(
            primary = colorScheme.primary,
            primaryVariant = colorScheme.primaryContainer,
            secondary = colorScheme.secondary,
            secondaryVariant = colorScheme.secondaryContainer,
            background = colorScheme.background,
            surface = colorScheme.surface,
            error = colorScheme.error,
            onPrimary = colorScheme.onPrimary,
            onSecondary = colorScheme.onSecondary,
            onBackground = colorScheme.onBackground,
            onSurface = colorScheme.onSurface,
            onError = colorScheme.onError
        )
    }

    Material2Theme(
        colors = colors,
        typography = Material2Typography(
            h1 = typography.displayLarge,
            h2 = typography.displayMedium,
            h3 = typography.displaySmall,
            h4 = typography.headlineMedium,
            h5 = typography.headlineSmall,
            h6 = typography.titleLarge,
            subtitle1 = typography.titleMedium,
            subtitle2 = typography.titleSmall,
            body1 = typography.bodyLarge,
            body2 = typography.bodyMedium,
            button = typography.labelLarge,
            caption = typography.bodySmall,
            overline = typography.labelSmall
        ),
        shapes = Material2Shapes(small = shapes.small, medium = shapes.medium, large = shapes.large)
    ) {
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentEnforcement provides false,
            Material2LocalContentColor provides colors.onBackground,
            Material3LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
