package org.ossreviewtoolkit.workbench.ui.packagedetails

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

import org.ossreviewtoolkit.workbench.awaitValue
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.libAId

class PackageDetailsViewModelTest : WordSpec({
    "state" should {
        "contain the details of the package" {
            val viewModel = PackageDetailsViewModel(createTestOrtModel(), libAId)

            val packageInfo = viewModel.state.awaitValue { it.packageInfo != null }.packageInfo.shouldNotBeNull()

            packageInfo.id shouldBe libAId
            packageInfo.pkg?.metadata?.id shouldBe libAId
            packageInfo.license.licenses.map { it.license.toString() } should containExactlyInAnyOrder(
                "Apache-2.0",
                "GPL-2.0-only"
            )
        }

        "be updated when the ORT API changes" {
            val ortModel = createTestOrtModel()
            val viewModel = PackageDetailsViewModel(ortModel, libAId)
            viewModel.state.awaitValue { it.packageInfo != null }

            // Also use the package configurations from the configuration directory, which curate the GPL finding.
            ortModel.switchUseOnlyResolvedConfiguration()

            viewModel.state.awaitValue { state ->
                state.packageInfo?.license?.licenses?.map { it.license.toString() } == listOf("Apache-2.0")
            }
        }
    }
})
