package org.ossreviewtoolkit.workbench.ui.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.ViewModelStoreProvider

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.workbench.ui.MenuItem

/**
 * The navigation within the screens of a single ORT result. It keeps its back stack and view models for as long as the
 * result is open, also while another result is shown or the UI is not composed. All functions must be called on the
 * UI thread.
 */
class ResultNavigation : ViewModelStoreOwner {
    /** Holds the view models of the top-level screens for as long as the result is open. */
    override val viewModelStore = ViewModelStore()

    /**
     * Holds one view model store per back stack entry, which is cleared when the entry is removed. It is kept outside
     * of the composition, so that the view models are not cleared when the UI stops showing this result.
     */
    val entryViewModelStores = ViewModelStoreProvider(this)

    /** The routes in the back stack, from the bottom to the top. */
    val backStack = mutableStateListOf<Route>(Route.Summary)

    /** The route of the screen that is shown. */
    val currentRoute: Route get() = backStack.last()

    private var isClosed = false

    /**
     * Navigate to the top-level screen of the menu [item]. This replaces the whole back stack, so that going back from
     * package details always returns to the screen they were opened from.
     */
    fun navigate(item: MenuItem) {
        if (isClosed) return

        backStack.clear()
        backStack += item.route
    }

    /** Open the details of the package with the given [id]. */
    fun openPackageDetails(id: Identifier) {
        if (isClosed) return

        backStack += Route.PackageDetails(id)
    }

    /** Go back to the previous screen. The top-level screen at the bottom of the back stack is never removed. */
    fun back() {
        if (isClosed || backStack.size <= 1) return

        backStack.removeAt(backStack.lastIndex)
    }

    /**
     * Clear the view models of all screens. Afterwards, all calls to this navigation are ignored, for example from UI
     * events that still arrive for a closed result.
     */
    fun close() {
        isClosed = true
        entryViewModelStores.clearAllKeys()
        viewModelStore.clear()
    }
}
