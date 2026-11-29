package org.ossreviewtoolkit.workbench.ui.issues

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.should

import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libBId

class IssuesViewModelTest : WordSpec({
    "state" should {
        "contain all issues" {
            val viewModel = IssuesViewModel(createTestOrtModel())

            val state = viewModel.awaitFilterOptions()

            state.issues.map { it.id to it.message } should containExactly(
                libBId to "Could not resolve the POM of lib-b."
            )
            state.filter.identifier.options should containExactly(libBId)
        }

        "contain only the issues that match the filter" {
            val viewModel = IssuesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateTextFilter("no match")

            val state = viewModel.state.awaitValueOfType<IssuesState.Success> { it.filter.text == "no match" }
            state.issues should beEmpty()
        }
    }
})

/** Wait for the filter options, which are initialized after the first [IssuesState.Success] state. */
private suspend fun IssuesViewModel.awaitFilterOptions() =
    state.awaitValueOfType<IssuesState.Success> { it.filter.identifier.options.isNotEmpty() }
