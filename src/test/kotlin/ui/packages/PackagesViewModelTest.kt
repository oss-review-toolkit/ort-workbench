package org.ossreviewtoolkit.workbench.ui.packages

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.collections.haveSize
import io.kotest.matchers.should

import org.ossreviewtoolkit.workbench.appId
import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libAId
import org.ossreviewtoolkit.workbench.libBId
import org.ossreviewtoolkit.workbench.libCId

class PackagesViewModelTest : WordSpec({
    "state" should {
        "contain the project and all packages" {
            val viewModel = PackagesViewModel(createTestOrtModel())

            val state = viewModel.awaitFilterOptions()

            state.packages.map { it.curatedPackage.metadata.id } should containExactly(appId, libAId, libBId, libCId)
            state.packages.single { it.curatedPackage.metadata.id == libBId }.issues should haveSize(1)
            state.packages.single { it.curatedPackage.metadata.id == libCId }.vulnerabilities should haveSize(1)
            state.filter.project.options should containExactly(appId)
            state.filter.scope.options should containExactly("compile", "test")
        }

        "contain only the packages that match the filter" {
            val viewModel = PackagesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateScopeFilter("test")

            val state = viewModel.state.awaitValueOfType<PackagesState.Success> {
                it.filter.scope.selectedItem == "test"
            }

            state.packages.map { it.curatedPackage.metadata.id } should containExactly(libCId)
        }

        "contain the project if only included packages are shown" {
            val viewModel = PackagesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateExclusionStatusFilter(ExclusionStatus.INCLUDED)

            val state = viewModel.state.awaitValueOfType<PackagesState.Success> {
                it.filter.exclusionStatus.selectedItem == ExclusionStatus.INCLUDED
            }

            state.packages.map { it.curatedPackage.metadata.id } should containExactly(appId, libAId, libBId, libCId)
        }

        "not contain the project if only excluded packages are shown" {
            val viewModel = PackagesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateExclusionStatusFilter(ExclusionStatus.EXCLUDED)

            val state = viewModel.state.awaitValueOfType<PackagesState.Success> {
                it.filter.exclusionStatus.selectedItem == ExclusionStatus.EXCLUDED
            }

            state.packages should beEmpty()
        }
    }
})

/** Wait for the filter options, which are initialized after the first [PackagesState.Success] state. */
private suspend fun PackagesViewModel.awaitFilterOptions() =
    state.awaitValueOfType<PackagesState.Success> { it.filter.project.options.isNotEmpty() }
