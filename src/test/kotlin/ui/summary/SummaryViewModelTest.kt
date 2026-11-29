package org.ossreviewtoolkit.workbench.ui.summary

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.nulls.beNull
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNot

import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel
import org.ossreviewtoolkit.workbench.testResultFile

class SummaryViewModelTest : WordSpec({
    "state" should {
        "contain a summary of the ORT result" {
            val viewModel = SummaryViewModel(createTestOrtModel())

            val state = viewModel.state.awaitValueOfType<SummaryState.Success>()

            with(state) {
                resultFileInfo.absolutePath shouldBe testResultFile.absolutePath
                resultFileInfo.vcs.url shouldBe "https://example.org/app.git"
                analyzerInfo.projectStats.packageManagerStats.keys should containExactly("Maven")
                scannerInfo shouldNot beNull()
                advisorInfo shouldNot beNull()
                evaluatorInfo shouldNot beNull()
            }
        }
    }
})
