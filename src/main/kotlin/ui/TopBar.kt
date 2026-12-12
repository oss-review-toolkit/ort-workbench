package org.ossreviewtoolkit.workbench.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

import org.jetbrains.compose.resources.imageResource

import org.ossreviewtoolkit.workbench.model.OrtModelInfo
import org.ossreviewtoolkit.workbench.ort_workbench.generated.resources.Res
import org.ossreviewtoolkit.workbench.ort_workbench.generated.resources.ort_white

// The elevation of menus in Material 2, which lightens them in the dark theme.
private val MENU_ELEVATION = 8.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    selectedOrtModel: OrtModelInfo?,
    ortModelInfos: List<OrtModelInfo>,
    onLoadFile: () -> Unit,
    onSelectModel: (OrtModelInfo) -> Unit,
    onCloseModel: (OrtModelInfo) -> Unit
) {
    TopAppBar(
        title = {
            Image(
                imageResource(Res.drawable.ort_white),
                contentDescription = "OSS Review Toolkit",
                contentScale = ContentScale.FillHeight,
                modifier = Modifier.height(56.dp).padding(vertical = 10.dp).width(200.dp)
            )
        },
        modifier = Modifier.zIndex(zIndex = 5f),
        actions = {
            OrtModelSelector(
                selectedOrtModel,
                ortModelInfos,
                onLoadFile = onLoadFile,
                onSelectModel = onSelectModel,
                onCloseModel = onCloseModel
            )
        },
        expandedHeight = 56.dp,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
fun OrtModelSelector(
    selectedOrtModel: OrtModelInfo?,
    ortModelInfos: List<OrtModelInfo>,
    onLoadFile: () -> Unit,
    onSelectModel: (OrtModelInfo) -> Unit,
    onCloseModel: (OrtModelInfo) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Box {
        TextButton(
            onClick = { expanded = !expanded },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
        ) {
            Text(selectedOrtModel?.name.orEmpty())

            val image = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore
            Icon(image, if (expanded) "expand" else "collapse")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(600.dp),
            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(MENU_ELEVATION),
            shadowElevation = MENU_ELEVATION
        ) {
            DropdownMenuItem(
                text = { Text("Open ORT result file", style = MaterialTheme.typography.titleMedium) },
                onClick = {
                    expanded = false
                    onLoadFile()
                }
            )

            val selectedBackground = MaterialTheme.colorScheme.background

            ortModelInfos.forEach { modelInfo ->
                HorizontalDivider()

                val projects = modelInfo.projectsByPackageManager.entries.joinToString { "${it.value} ${it.key}" }

                DropdownMenuItem(
                    text = {
                        ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(modelInfo.name, fontWeight = FontWeight.Bold, overflow = TextOverflow.Ellipsis)

                                Text(modelInfo.filePath, overflow = TextOverflow.Ellipsis)

                                Text("Projects: $projects", fontStyle = FontStyle.Italic)
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectModel(modelInfo)
                    },
                    modifier = Modifier.fillMaxWidth().then(
                        if (modelInfo == selectedOrtModel) Modifier.background(selectedBackground) else Modifier
                    ),
                    trailingIcon = {
                        IconButton(onClick = { onCloseModel(modelInfo) }, modifier = Modifier.size(16.dp)) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "close",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}
