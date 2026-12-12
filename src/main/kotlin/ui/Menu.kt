package org.ossreviewtoolkit.workbench.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

import org.ossreviewtoolkit.utils.ort.ORT_VERSION
import org.ossreviewtoolkit.workbench.composables.Preview
import org.ossreviewtoolkit.workbench.composables.Tooltip

/**
 * The main menu. The [currentItem] is only read inside of the menu, so that a change of it only recomposes the menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Menu(
    currentItem: () -> MenuItem?,
    useOnlyResolvedConfiguration: Boolean,
    onSwitchUseOnlyResolvedConfiguration: () -> Unit,
    onSelectMenuItem: (MenuItem) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxHeight().width(200.dp).zIndex(zIndex = 3f),
        tonalElevation = 8.dp,
        shadowElevation = 8.dp
    ) {
        val currentMenuItem = currentItem()

        Column(
            modifier = Modifier.padding(vertical = 20.dp)
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                MenuItem.entries.filter { it != MenuItem.SETTINGS }.forEach { item ->
                    MenuRow(item, currentMenuItem) { onSelectMenuItem(item) }
                }

                Box(modifier = Modifier.weight(1f))

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Use only resolved configuration",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )

                    TooltipArea(
                        tooltipPlacement = TooltipPlacement.ComponentRect(
                            anchor = Alignment.TopCenter,
                            alignment = Alignment.TopCenter
                        ),
                        tooltip = {
                            Tooltip(
                                """
                                    Use only the resolved configuration from the ORT result and ignore the local ORT
                                    config directory. This can be disabled to test local configuration changes, but be
                                    aware that this can lead to inconsistent results when the ORT result was created
                                    with different configuration.
                                    Please note that this setting currently only affects package configurations and
                                    resolutions.
                                """.trimIndent()
                            )
                        }
                    ) {
                        Switch(
                            checked = useOnlyResolvedConfiguration,
                            onCheckedChange = { onSwitchUseOnlyResolvedConfiguration() }
                        )
                    }
                }

                HorizontalDivider()

                MenuRow(MenuItem.SETTINGS, currentMenuItem) { onSelectMenuItem(MenuItem.SETTINGS) }

                HorizontalDivider()

                Text(
                    "ORT version $ORT_VERSION",
                    modifier = Modifier.fillMaxWidth().padding(top = 15.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun MenuRow(item: MenuItem, currentItem: MenuItem?, onSelect: () -> Unit) {
    val isCurrent = item == currentItem
    val currentBackground = MaterialTheme.colorScheme.background

    Row(
        modifier = Modifier.clickable { onSelect() }
            .then(if (isCurrent) Modifier.background(currentBackground) else Modifier)
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(item.icon, contentDescription = item.label)

        Text(
            text = item.label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
@Preview
private fun MenuPreview() {
    Preview {
        Menu(currentItem = { MenuItem.SUMMARY }, true, {}, {})
    }
}
