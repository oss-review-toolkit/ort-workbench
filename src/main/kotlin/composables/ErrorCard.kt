package org.ossreviewtoolkit.workbench.composables

import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ErrorCard(message: String) {
    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.error)) {
        Text(text = message)
    }
}

@Composable
@Preview
private fun ErrorCardPreview() {
    Preview {
        ErrorCard("Some error message.")
    }
}
