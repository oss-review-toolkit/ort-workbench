package org.ossreviewtoolkit.workbench.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/**
 * An entry on the navigation backstack that contains the [screen] configuration and the associated [viewModel].
 */
class BackstackEntry(val screen: Screen<*>) {
    private val viewModelStore = ViewModelStore()

    val viewModel: ViewModel = ViewModelProvider.create(
        viewModelStore,
        viewModelFactory { initializer { screen.createViewModel() } }
    )[ViewModel::class]

    /**
     * Clear the [viewModel], which cancels its coroutines. Afterwards, this entry should not be used anymore.
     */
    fun clear() {
        viewModelStore.clear()
    }
}

/**
 * Get the [ViewModel] of type [VM].
 */
inline fun <reified VM : ViewModel> BackstackEntry.viewModel(): VM = viewModel as VM
