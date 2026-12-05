package org.ossreviewtoolkit.workbench.composables

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

private val APP_BAR_HEIGHT = 56.dp

// The width of the navigation icon slot, so that the title starts at 72dp like in the Material 2 app bar.
private val NAVIGATION_ICON_WIDTH = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenAppBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        modifier = Modifier.zIndex(1f),
        title = title,
        navigationIcon = {
            if (navigationIcon != null) {
                Row(modifier = Modifier.width(NAVIGATION_ICON_WIDTH), verticalAlignment = Alignment.CenterVertically) {
                    navigationIcon()
                }
            }
        },
        // Limit the height of the actions to the height of the app bar like in Material 2, as Material 3 does not.
        actions = {
            Row(
                modifier = Modifier.height(APP_BAR_HEIGHT),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        },
        expandedHeight = APP_BAR_HEIGHT,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}
