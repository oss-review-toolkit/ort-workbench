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
    "model" should {
        "contain the details of the package" {
            val viewModel = PackageDetailsViewModel(createTestOrtModel(), libAId)

            val packageInfo = viewModel.model.awaitValue { it.packageInfo != null }.packageInfo.shouldNotBeNull()

            packageInfo.id shouldBe libAId
            packageInfo.pkg?.metadata?.id shouldBe libAId
            packageInfo.license.licenses.map { it.license.toString() } should containExactlyInAnyOrder(
                "Apache-2.0",
                "GPL-2.0-only"
            )
        }
    }
})
