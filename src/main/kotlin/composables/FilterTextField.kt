package org.ossreviewtoolkit.workbench.composables

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.flow.drop

private const val CONTAINER_ALPHA = 0.12f
private const val HINT_ALPHA = 0.7f

@Composable
fun FilterTextField(
    filterText: String,
    onFilterChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Filter",
    image: ImageVector = Icons.Default.Filter
) {
    val state = rememberTextFieldState(filterText)
    val currentOnFilterChange by rememberUpdatedState(onFilterChange)

    // Only update the text if the filter text changes. A side effect would run on every recomposition, and could reset
    // text that was typed before the change was reported back as the filter text.
    @Suppress("UnnecessaryLaunchedEffect")
    LaunchedEffect(filterText) {
        if (state.text.toString() != filterText) state.setTextAndPlaceCursorAtEnd(filterText)
    }

    LaunchedEffect(state) {
        // Skip the initial emission, only report actual changes.
        snapshotFlow { state.text.toString() }.drop(1).collect { currentOnFilterChange(it) }
    }

    TextField(
        state = state,
        placeholder = { Text(label) },
        lineLimits = TextFieldLineLimits.SingleLine,
        leadingIcon = { Icon(image, label) },
        shape = RoundedCornerShape(10.dp),
        colors = TextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onPrimary,
            unfocusedTextColor = MaterialTheme.colorScheme.onPrimary,
            focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = CONTAINER_ALPHA),
            unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = CONTAINER_ALPHA),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedLeadingIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = HINT_ALPHA),
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = HINT_ALPHA),
            focusedPlaceholderColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = HINT_ALPHA),
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = HINT_ALPHA)
        ),
        modifier = modifier.widthIn(max = 300.dp)
    )
}

@Composable
@Preview
private fun FilterTextFieldPreview() {
    FilterTextField("Filter text", onFilterChange = {})
}
