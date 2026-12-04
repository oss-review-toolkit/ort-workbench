package org.ossreviewtoolkit.workbench.ui.navigation

import androidx.lifecycle.viewModelScope

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

import kotlinx.coroutines.isActive

import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libAId
import org.ossreviewtoolkit.workbench.ui.MainScreen
import org.ossreviewtoolkit.workbench.ui.MenuItem
import org.ossreviewtoolkit.workbench.ui.WorkbenchController

class ResultNavigationTest : WordSpec({
    "ResultNavigation" should {
        "show the summary first" {
            val ortModel = createTestOrtModel()
            val navigation = ResultNavigation(WorkbenchController(), ortModel)

            navigation.currentScreen shouldBe MainScreen.Summary(ortModel)
        }

        "only create the screens that were opened" {
            val ortModel = createTestOrtModel()
            val navigation = ResultNavigation(WorkbenchController(), ortModel)
            navigation.backStack should containExactly(MainScreen.Summary(ortModel))

            navigation.navigate(MenuItem.ISSUES)
            navigation.navigate(MenuItem.SUMMARY)

            navigation.backStack should containExactly(MainScreen.Issues(ortModel), MainScreen.Summary(ortModel))
        }

        "navigate to the screen of a menu item" {
            val ortModel = createTestOrtModel()
            val navigation = ResultNavigation(WorkbenchController(), ortModel)

            navigation.navigate(MenuItem.ISSUES)

            navigation.currentScreen shouldBe MainScreen.Issues(ortModel)
        }

        "open the details of a package and go back" {
            val ortModel = createTestOrtModel()
            val navigation = ResultNavigation(WorkbenchController(), ortModel)
            navigation.navigate(MenuItem.PACKAGES)

            navigation.openPackageDetails(libAId)

            navigation.currentScreen shouldBe MainScreen.PackageDetails(ortModel, libAId)

            navigation.back()

            navigation.currentScreen shouldBe MainScreen.Packages(ortModel)
        }

        "remove the package details when navigating via the menu" {
            val ortModel = createTestOrtModel()
            val navigation = ResultNavigation(WorkbenchController(), ortModel)
            navigation.navigate(MenuItem.PACKAGES)
            navigation.openPackageDetails(libAId)
            val viewModel = navigation.backstackEntry.value.shouldNotBeNull().viewModel

            navigation.navigate(MenuItem.ISSUES)

            navigation.backStack should containExactly(
                MainScreen.Summary(ortModel),
                MainScreen.Packages(ortModel),
                MainScreen.Issues(ortModel)
            )
            viewModel.viewModelScope.isActive shouldBe false
        }

        "close the view model of the shown screen when it is closed" {
            val navigation = ResultNavigation(WorkbenchController(), createTestOrtModel())
            val viewModel = navigation.backstackEntry.value.shouldNotBeNull().viewModel

            navigation.close()

            viewModel.viewModelScope.isActive shouldBe false
        }

        "ignore navigation after it is closed" {
            val ortModel = createTestOrtModel()
            val navigation = ResultNavigation(WorkbenchController(), ortModel)
            navigation.close()

            navigation.navigate(MenuItem.ISSUES)
            navigation.openPackageDetails(libAId)

            navigation.currentScreen shouldBe MainScreen.Summary(ortModel)
        }
    }
})

private val ResultNavigation.currentScreen get() = backstackEntry.value?.screen
