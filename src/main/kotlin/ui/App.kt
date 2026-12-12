package org.ossreviewtoolkit.workbench.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragAndDropTransferAction
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

import java.awt.datatransfer.DataFlavor
import java.io.File

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

import org.jetbrains.compose.resources.imageResource

import org.ossreviewtoolkit.utils.common.enumSetOf
import org.ossreviewtoolkit.utils.common.titlecase
import org.ossreviewtoolkit.workbench.composables.FileDialog
import org.ossreviewtoolkit.workbench.model.OrtApiState
import org.ossreviewtoolkit.workbench.model.OrtModel
import org.ossreviewtoolkit.workbench.ort_workbench.generated.resources.Res
import org.ossreviewtoolkit.workbench.ort_workbench.generated.resources.ort_black
import org.ossreviewtoolkit.workbench.ort_workbench.generated.resources.ort_white
import org.ossreviewtoolkit.workbench.theme.OrtWorkbenchTheme
import org.ossreviewtoolkit.workbench.theme.isLight
import org.ossreviewtoolkit.workbench.ui.dependencies.Dependencies
import org.ossreviewtoolkit.workbench.ui.dependencies.DependenciesViewModel
import org.ossreviewtoolkit.workbench.ui.issues.Issues
import org.ossreviewtoolkit.workbench.ui.issues.IssuesViewModel
import org.ossreviewtoolkit.workbench.ui.navigation.ResultNavigation
import org.ossreviewtoolkit.workbench.ui.navigation.Route
import org.ossreviewtoolkit.workbench.ui.packagedetails.PackageDetails
import org.ossreviewtoolkit.workbench.ui.packagedetails.PackageDetailsViewModel
import org.ossreviewtoolkit.workbench.ui.packages.Packages
import org.ossreviewtoolkit.workbench.ui.packages.PackagesViewModel
import org.ossreviewtoolkit.workbench.ui.settings.Settings
import org.ossreviewtoolkit.workbench.ui.settings.SettingsViewModel
import org.ossreviewtoolkit.workbench.ui.summary.Summary
import org.ossreviewtoolkit.workbench.ui.summary.SummaryViewModel
import org.ossreviewtoolkit.workbench.ui.violations.Violations
import org.ossreviewtoolkit.workbench.ui.violations.ViolationsViewModel
import org.ossreviewtoolkit.workbench.ui.vulnerabilities.Vulnerabilities
import org.ossreviewtoolkit.workbench.ui.vulnerabilities.VulnerabilitiesViewModel

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun App(controller: WorkbenchController) {
    val settings by controller.settings.collectAsState()
    val ortModel by controller.ortModel.collectAsState()
    val apiState = ortModel?.state?.collectAsState()?.value

    val scope = rememberCoroutineScope()

    fun loadResult() = scope.launch {
        val isNotLoadingFile = controller.ortModels.value.none {
            it.state.value in enumSetOf(OrtApiState.LOADING_RESULT, OrtApiState.PROCESSING_RESULT)
        }

        if (isNotLoadingFile && !controller.openResultDialog.isAwaiting) {
            val path = controller.openResultDialog.awaitResult()
            if (path != null) controller.openOrtResult(path.toFile())
        }
    }

    OrtWorkbenchTheme(settings.theme) {
        var isDragging by remember { mutableStateOf(false) }

        val dragAndDropTarget = remember {
            object : DragAndDropTarget {
                override fun onStarted(event: DragAndDropEvent) {
                    isDragging = true
                }

                override fun onEnded(event: DragAndDropEvent) {
                    isDragging = false
                }

                override fun onDrop(event: DragAndDropEvent): Boolean {
                    with(event.awtTransferable) {
                        if (!isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return false

                        @Suppress("UNCHECKED_CAST")
                        val files = getTransferData(DataFlavor.javaFileListFlavor) as List<File>

                        scope.launch {
                            files.forEach { file -> controller.openOrtResult(file) }
                        }

                        return true
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.dragAndDropTarget(
                shouldStartDragAndDrop = { it.action == DragAndDropTransferAction.Copy },
                target = dragAndDropTarget
            ),
            color = when {
                isDragging -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.background
            }
        ) {
            if (apiState == OrtApiState.READY) {
                MainLayout(controller, ::loadResult)
            } else {
                LoadResult(controller, ::loadResult)
            }

            if (controller.openResultDialog.isAwaiting) {
                FileDialog(
                    title = "Load ORT result",
                    isLoad = true,
                    fileExtensionFilter = listOf("json", "yml"),
                    onResult = { controller.openResultDialog.onResult(it) }
                )
            }
        }
    }
}

@Composable
fun MainLayout(controller: WorkbenchController, onLoadResult: () -> Unit) {
    val ortModelState = controller.ortModel.collectAsState()
    val ortModel = ortModelState.value ?: return
    val error by controller.error.collectAsState()

    // The UI can still show a result for a moment after it was closed, then there is no navigation anymore.
    val navigation = controller.getNavigation(ortModel) ?: return

    Column {
        val ortModels by controller.ortModels.collectAsState()
        val ortModelInfos by combine(ortModels.map { it.info }) { it.filterNotNull() }.collectAsState(emptyList())
        val selectedOrtModelInfo by ortModel.info.collectAsState()
        val useOnlyResolvedConfiguration by ortModel.useOnlyResolvedConfiguration.collectAsState()

        TopBar(
            selectedOrtModelInfo,
            ortModelInfos,
            onLoadFile = onLoadResult,
            onSelectModel = { controller.selectOrtModel(it) },
            onCloseModel = { controller.closeOrtModel(it) }
        )

        error?.let { ErrorBanner(it, onDismiss = controller::clearError) }

        Row {
            Menu(
                navigation.currentRoute.menuItem,
                useOnlyResolvedConfiguration = useOnlyResolvedConfiguration,
                onSwitchUseOnlyResolvedConfiguration = { ortModel.switchUseOnlyResolvedConfiguration() },
                onSelectMenuItem = navigation::navigate
            )

            Content(controller, ortModel, navigation)
        }
    }
}

@Composable
private fun Content(controller: WorkbenchController, ortModel: OrtModel, navigation: ResultNavigation) {
    // Use a separate composition per result, so that the remembered entry decorators and the saved UI state of the
    // screens are never shared between results.
    key(navigation) {
        NavDisplay(
            backStack = navigation.backStack,
            onBack = navigation::back,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(navigation.entryViewModelStores)
            ),
            entryProvider = entryProvider {
                // The view models of the top-level screens are stored in the navigation, so that they are kept while
                // other screens are shown.
                entry<Route.Summary> { Summary(viewModel(navigation) { SummaryViewModel(ortModel) }) }

                entry<Route.Packages> {
                    Packages(viewModel(navigation) { PackagesViewModel(ortModel) }, navigation::openPackageDetails)
                }

                entry<Route.Dependencies> { Dependencies(viewModel(navigation) { DependenciesViewModel(ortModel) }) }
                entry<Route.Issues> { Issues(viewModel(navigation) { IssuesViewModel(ortModel) }) }
                entry<Route.RuleViolations> { Violations(viewModel(navigation) { ViolationsViewModel(ortModel) }) }

                entry<Route.Vulnerabilities> {
                    Vulnerabilities(viewModel(navigation) { VulnerabilitiesViewModel(ortModel) })
                }

                entry<Route.Settings> { Settings(viewModel(navigation) { SettingsViewModel(controller) }) }

                // The view model of the package details is stored in the back stack entry, so that it is cleared when
                // the entry is removed.
                entry<Route.PackageDetails> { route ->
                    PackageDetails(viewModel { PackageDetailsViewModel(ortModel, route.id) }, navigation::back)
                }
            }
        )
    }
}

@Composable
private fun LoadResult(controller: WorkbenchController, onLoadResult: () -> Unit) {
    val ortModelState = controller.ortModel.collectAsState()
    val ortModel = ortModelState.value
    val apiState = ortModel?.state?.collectAsState()?.value
    val controllerError by controller.error.collectAsState()
    val ortModelError = ortModel?.error?.collectAsState()?.value
    val error = controllerError ?: ortModelError

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(25.dp, alignment = Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val resource = if (MaterialTheme.colorScheme.isLight()) Res.drawable.ort_black else Res.drawable.ort_white

        Image(imageResource(resource), contentDescription = "OSS Review Toolkit")

        if (apiState in listOf(OrtApiState.LOADING_RESULT, OrtApiState.PROCESSING_RESULT)) {
            CircularProgressIndicator()
            Text("${apiState?.name.orEmpty().replace("_", " ").titlecase()}...")
        } else {
            Button(onClick = onLoadResult) {
                Text("Load ORT Result")
            }
        }

        error?.let {
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text(text = it, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(message, modifier = Modifier.weight(1f))

            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss")
            }
        }
    }
}
