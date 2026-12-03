package org.ossreviewtoolkit.workbench.ui.navigation

import kotlinx.coroutines.flow.StateFlow

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.workbench.model.OrtModel
import org.ossreviewtoolkit.workbench.navigation.BackstackEntry
import org.ossreviewtoolkit.workbench.navigation.NavController
import org.ossreviewtoolkit.workbench.navigation.Screen
import org.ossreviewtoolkit.workbench.ui.MainScreen
import org.ossreviewtoolkit.workbench.ui.MenuItem
import org.ossreviewtoolkit.workbench.ui.WorkbenchController

/**
 * The navigation within the screens of a single ORT result, which is shown by the [ortModel]. It keeps its back stack
 * for as long as the result is open, also while another result is shown. All functions must be called on the UI thread.
 */
class ResultNavigation(private val controller: WorkbenchController, private val ortModel: OrtModel) {
    // Only create the view model of the summary, the view models of the other screens are created when they are
    // opened for the first time.
    private val navController = NavController(MainScreen.Summary(ortModel))

    private var isClosed = false

    /** The entry at the top of the back stack, which is the one that is shown. */
    val backstackEntry: StateFlow<BackstackEntry?> = navController.backstackEntry

    /** The screens in the back stack, from the bottom to the top. */
    val backStack: List<Screen<*>> get() = navController.screens

    /**
     * Navigate to the top-level screen of the menu [item]. All package details are removed from the back stack, so that
     * going back from package details always returns to the screen they were opened from.
     */
    fun navigate(item: MenuItem) {
        if (isClosed) return

        val screen = when (item) {
            MenuItem.DEPENDENCIES -> MainScreen.Dependencies(ortModel)
            MenuItem.ISSUES -> MainScreen.Issues(ortModel)
            MenuItem.PACKAGES -> MainScreen.Packages(ortModel)
            MenuItem.RULE_VIOLATIONS -> MainScreen.RuleViolations(ortModel)
            MenuItem.SETTINGS -> MainScreen.Settings(controller)
            MenuItem.SUMMARY -> MainScreen.Summary(ortModel)
            MenuItem.VULNERABILITIES -> MainScreen.Vulnerabilities(ortModel)
        }

        navController.removeAll { it is MainScreen.PackageDetails }
        navController.navigate(screen, launchSingleTop = true)
    }

    /** Open the details of the package with the given [id]. */
    fun openPackageDetails(id: Identifier) {
        if (isClosed) return

        navController.navigate(MainScreen.PackageDetails(ortModel, id), launchSingleTop = false)
    }

    /** Go back to the previous screen. */
    fun back() {
        if (isClosed) return

        navController.back()
    }

    /**
     * Close the view models of all screens. Afterwards, all calls to this navigation are ignored, for example from UI
     * events that still arrive for a closed result.
     */
    fun close() {
        isClosed = true
        navController.close()
    }
}
