package org.ossreviewtoolkit.workbench.ui.vulnerabilities

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.should

import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libCId

class VulnerabilitiesViewModelTest : WordSpec({
    "state" should {
        "contain all vulnerabilities" {
            val viewModel = VulnerabilitiesViewModel(createTestOrtModel())

            val state = viewModel.awaitFilterOptions()

            state.vulnerabilities.map { it.id to it.pkg } should containExactly("CVE-2026-0001" to libCId)
            state.filter.advisor.options should containExactly("OSV")
        }

        "contain only the vulnerabilities that match the filter" {
            val viewModel = VulnerabilitiesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateTextFilter("no match")

            val state = viewModel.state.awaitValueOfType<VulnerabilitiesState.Success> { it.filter.text == "no match" }
            state.vulnerabilities should beEmpty()
        }
    }
})

/** Wait for the filter options, which are initialized after the first [VulnerabilitiesState.Success] state. */
private suspend fun VulnerabilitiesViewModel.awaitFilterOptions() =
    state.awaitValueOfType<VulnerabilitiesState.Success> { it.filter.advisor.options.isNotEmpty() }
