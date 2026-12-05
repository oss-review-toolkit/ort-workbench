package org.ossreviewtoolkit.workbench.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import org.ossreviewtoolkit.workbench.model.FilterData

// The elevation of menus in Material 2, which lightens them in the dark theme.
private val MENU_ELEVATION = 8.dp

@Composable
fun <T : Any> FilterButton(
    data: FilterData<T>,
    label: String,
    onFilterChange: (T?) -> Unit,
    convert: (T) -> String = { it.toString() }
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
        ) {
            if (data.selectedItem == null) {
                Text(label, overflow = TextOverflow.Ellipsis)
            } else {
                Text("$label: ${convert(data.selectedItem)}", overflow = TextOverflow.Ellipsis)
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(MENU_ELEVATION),
            shadowElevation = MENU_ELEVATION
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        "No filter",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = FontStyle.Italic,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                onClick = {
                    expanded = false
                    onFilterChange(null)
                }
            )

            data.options.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            convert(item),
                            style = MaterialTheme.typography.titleMedium,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        expanded = false
                        onFilterChange(item)
                    }
                )
            }
        }
    }
}
