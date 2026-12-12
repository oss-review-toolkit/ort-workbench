package org.ossreviewtoolkit.workbench.ui.violations

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.should

import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libAId
import org.ossreviewtoolkit.workbench.libCId

class ViolationsViewModelTest : WordSpec({
    "state" should {
        "contain all rule violations" {
            val viewModel = ViolationsViewModel(createTestOrtModel())

            val state = viewModel.awaitFilterOptions()

            state.violations.map { it.rule to it.pkg } should containExactly(
                "COPYLEFT_IN_SOURCE" to libAId,
                "VULNERABILITY" to libCId
            )
            state.filter.rule.options should containExactly("COPYLEFT_IN_SOURCE", "VULNERABILITY")
        }

        "contain only the rule violations that match the filter" {
            val viewModel = ViolationsViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateRuleFilter("VULNERABILITY")

            val state = viewModel.state.awaitValueOfType<ViolationsState.Success> {
                it.filter.rule.selectedItem == "VULNERABILITY"
            }

            state.violations.map { it.rule } should containExactly("VULNERABILITY")
        }
    }
})

/** Wait for the filter options, which are initialized after the first [ViolationsState.Success] state. */
private suspend fun ViolationsViewModel.awaitFilterOptions() =
    state.awaitValueOfType<ViolationsState.Success> { it.filter.rule.options.isNotEmpty() }
