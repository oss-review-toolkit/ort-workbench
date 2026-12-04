package org.ossreviewtoolkit.workbench.ui

import androidx.lifecycle.viewModelScope

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

import kotlin.time.Duration.Companion.seconds

import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withTimeout

import org.ossreviewtoolkit.workbench.awaitValue
import org.ossreviewtoolkit.workbench.createTestViewModel
import org.ossreviewtoolkit.workbench.testResultFile

class WorkbenchControllerTest : WordSpec({
    "closeOrtModel()" should {
        "close the view models of the result" {
            val controller = WorkbenchController()
            controller.openOrtResult(testResultFile)
            val ortModel = controller.ortModel.value.shouldNotBeNull()
            val navigation = controller.getNavigation(ortModel).shouldNotBeNull()
            val viewModel = navigation.viewModelStore.createTestViewModel()

            controller.closeOrtModel(ortModel.info.awaitValue { it != null }.shouldNotBeNull())

            // Wait until the view model scope is cancelled, which happens asynchronously.
            withTimeout(30.seconds) { viewModel.viewModelScope.coroutineContext.job.join() }
            viewModel.viewModelScope.isActive shouldBe false
        }
    }
})
