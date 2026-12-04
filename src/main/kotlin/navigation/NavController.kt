package org.ossreviewtoolkit.workbench.navigation

import androidx.lifecycle.ViewModel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The [NavController] manages the navigation backstack.
 */
class NavController(
    /**
     * The initial [Screen] to navigate to.
     */
    vararg initialScreens: Screen<*>
) {
    private val backstack = ArrayDeque<BackstackEntry>()

    private val _backstackEntry = MutableStateFlow<BackstackEntry?>(null)

    /**
     * A [StateFlow] that gets updated with the [BackstackEntry] currently at the top of the backstack.
     */
    val backstackEntry: StateFlow<BackstackEntry?> = _backstackEntry

    /**
     * The screens in the backstack, from the bottom to the top.
     */
    val screens: List<Screen<*>> get() = backstack.map { it.screen }

    init {
        initialScreens.forEach {
            navigate(it, launchSingleTop = false)
        }
    }

    /**
     * Navigate to the provided [screen]. If [launchSingleTop] is true and there is already an equal screen in the
     * backstack, this screen will be moved to the top of the backstack instead of creating a new one.
     */
    fun navigate(screen: Screen<*>, launchSingleTop: Boolean = true) {
        val reuseEntry = if (launchSingleTop) backstack.find { it.screen == screen } else null

        if (reuseEntry != null) {
            backstack.remove(reuseEntry)
            backstack.addLast(reuseEntry)
        } else {
            val newEntry = BackstackEntry(screen)
            backstack.addLast(newEntry)
        }

        _backstackEntry.value = backstack.last()
    }

    /**
     * Remove all entries whose screen matches the [predicate] from the backstack and clear their
     * [ViewModel]s.
     */
    fun removeAll(predicate: (Screen<*>) -> Boolean) {
        val entries = backstack.filter { predicate(it.screen) }
        if (entries.isEmpty()) return

        backstack.removeAll(entries)
        entries.forEach { it.clear() }
        _backstackEntry.value = backstack.lastOrNull()
    }

    /**
     * Remove the topmost item from the backstack.
     */
    fun back() {
        backstack.removeLastOrNull()?.let { entry ->
            entry.clear()
            _backstackEntry.value = backstack.lastOrNull()
        }
    }

    /**
     * Call this function when removing this [NavController]. This will clear all [ViewModel]s in the
     * backstack to ensure that all resources are released.
     */
    fun close() {
        backstack.forEach { it.clear() }
    }
}
