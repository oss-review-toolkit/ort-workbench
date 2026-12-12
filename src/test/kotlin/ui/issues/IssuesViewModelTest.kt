package org.ossreviewtoolkit.workbench.ui.issues

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.collections.shouldBeSingle
import io.kotest.matchers.collections.shouldBeSingleton
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libBId

class IssuesViewModelTest : WordSpec({
    "state" should {
        "contain all issues" {
            val viewModel = IssuesViewModel(createTestOrtModel())

            val state = viewModel.awaitFilterOptions()

            state.issues shouldBeSingleton {
                it.id shouldBe libBId
                it.message shouldBe "Could not resolve the POM of lib-b."
                it.affectedPath shouldBe "lib-b/pom.xml"
            }

            state.filter.identifier.options should containExactly(libBId)
        }

        "contain only the issues that match the filter" {
            val viewModel = IssuesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateTextFilter("no match")

            val state = viewModel.state.awaitValueOfType<IssuesState.Success> { it.filter.text == "no match" }
            state.issues should beEmpty()
        }

        "contain the issues with an affected path that matches the text filter" {
            val viewModel = IssuesViewModel(createTestOrtModel())
            viewModel.awaitFilterOptions()

            viewModel.updateTextFilter("lib-b/pom")

            val state = viewModel.state.awaitValueOfType<IssuesState.Success> { it.filter.text == "lib-b/pom" }
            state.issues.map { it.id } should containExactly(libBId)
        }

        "be updated when the ORT API changes" {
            val ortModel = createTestOrtModel()
            val viewModel = IssuesViewModel(ortModel)
            viewModel.awaitFilterOptions().issues.shouldBeSingle().resolutions should beEmpty()

            // Also use the resolutions from the configuration directory.
            ortModel.switchUseOnlyResolvedConfiguration()

            val state = viewModel.state.awaitValueOfType<IssuesState.Success> {
                it.issues.singleOrNull()?.resolutions?.isNotEmpty() == true
            }

            state.issues.shouldBeSingle().resolutions.map { it.comment } should containExactly("The POM is not needed.")
        }
    }
})

/** Wait for the filter options, which are initialized after the first [IssuesState.Success] state. */
private suspend fun IssuesViewModel.awaitFilterOptions() =
    state.awaitValueOfType<IssuesState.Success> { it.filter.identifier.options.isNotEmpty() }
