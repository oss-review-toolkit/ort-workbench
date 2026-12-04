package org.ossreviewtoolkit.workbench.ui.navigation

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.workbench.ui.MenuItem

/** The key of a screen in the back stack of a [ResultNavigation]. */
sealed class Route(
    /** The menu item of a top-level screen, or null if the screen is not shown in the menu. */
    val menuItem: MenuItem? = null
) {
    data object Summary : Route(MenuItem.SUMMARY)
    data object Packages : Route(MenuItem.PACKAGES)
    data object Dependencies : Route(MenuItem.DEPENDENCIES)
    data object Issues : Route(MenuItem.ISSUES)
    data object RuleViolations : Route(MenuItem.RULE_VIOLATIONS)
    data object Vulnerabilities : Route(MenuItem.VULNERABILITIES)
    data object Settings : Route(MenuItem.SETTINGS)

    data class PackageDetails(val id: Identifier) : Route()
}

/** The route of the top-level screen of this menu item. */
val MenuItem.route: Route
    get() = when (this) {
        MenuItem.SUMMARY -> Route.Summary
        MenuItem.PACKAGES -> Route.Packages
        MenuItem.DEPENDENCIES -> Route.Dependencies
        MenuItem.ISSUES -> Route.Issues
        MenuItem.RULE_VIOLATIONS -> Route.RuleViolations
        MenuItem.VULNERABILITIES -> Route.Vulnerabilities
        MenuItem.SETTINGS -> Route.Settings
    }
