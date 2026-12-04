package org.ossreviewtoolkit.workbench.ui.navigation

import androidx.lifecycle.viewModelScope

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

import kotlinx.coroutines.isActive

import org.ossreviewtoolkit.workbench.createTestViewModel
import org.ossreviewtoolkit.workbench.libAId
import org.ossreviewtoolkit.workbench.ui.MenuItem

class ResultNavigationTest : WordSpec({
    "ResultNavigation" should {
        "show the summary first" {
            val navigation = ResultNavigation()

            navigation.currentRoute shouldBe Route.Summary
        }

        "navigate to the screen of a menu item" {
            val navigation = ResultNavigation()

            navigation.navigate(MenuItem.ISSUES)

            navigation.currentRoute shouldBe Route.Issues
        }

        "open the details of a package and go back" {
            val navigation = ResultNavigation()
            navigation.navigate(MenuItem.PACKAGES)

            navigation.openPackageDetails(libAId)

            navigation.currentRoute shouldBe Route.PackageDetails(libAId)

            navigation.back()

            navigation.currentRoute shouldBe Route.Packages
        }

        "not go back from a top-level screen" {
            val navigation = ResultNavigation()
            navigation.navigate(MenuItem.ISSUES)

            navigation.back()

            navigation.backStack should containExactly(Route.Issues)
        }

        "remove the package details when navigating via the menu" {
            val navigation = ResultNavigation()
            navigation.navigate(MenuItem.PACKAGES)
            navigation.openPackageDetails(libAId)

            navigation.navigate(MenuItem.ISSUES)

            navigation.backStack should containExactly(Route.Issues)
        }

        "clear all view models when it is closed" {
            val navigation = ResultNavigation()
            val viewModel = navigation.viewModelStore.createTestViewModel()
            val entryViewModel =
                navigation.entryViewModelStores.getOrCreate(Route.PackageDetails(libAId)).createTestViewModel()

            navigation.close()

            viewModel.viewModelScope.isActive shouldBe false
            entryViewModel.viewModelScope.isActive shouldBe false
        }

        "ignore navigation after it is closed" {
            val navigation = ResultNavigation()
            navigation.close()

            navigation.navigate(MenuItem.ISSUES)
            navigation.openPackageDetails(libAId)

            navigation.currentRoute shouldBe Route.Summary
        }
    }
})
