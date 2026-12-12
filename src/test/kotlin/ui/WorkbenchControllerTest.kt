package org.ossreviewtoolkit.workbench.ui

import androidx.lifecycle.viewModelScope

import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.spec.style.WordSpec
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

import kotlin.time.Duration.Companion.seconds

import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withTimeout

import org.ossreviewtoolkit.workbench.awaitLoadedInfo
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

            controller.closeOrtModel(ortModel.awaitLoadedInfo())

            // Wait until the view model scope is cancelled, which happens asynchronously.
            withTimeout(30.seconds) { viewModel.viewModelScope.coroutineContext.job.join() }
            viewModel.viewModelScope.isActive shouldBe false
        }

        "remove the info of the result" {
            val controller = WorkbenchController()
            controller.openOrtResult(testResultFile)
            val info = controller.ortModel.value.shouldNotBeNull().awaitLoadedInfo()
            controller.ortModelInfos.awaitValue { info in it }

            controller.closeOrtModel(info)

            controller.ortModelInfos.awaitValue { it.isEmpty() } should beEmpty()
        }
    }

    "loadResult()" should {
        "open the result that is chosen in the dialog" {
            val controller = WorkbenchController()

            controller.loadResult()
            controller.openResultDialog.isAwaiting shouldBe true
            controller.openResultDialog.onResult(testResultFile.toPath())

            // The info is updated asynchronously, so wait until it contains the file path.
            val infos = controller.ortModelInfos.awaitValue { infos -> infos.any { it.filePath.isNotEmpty() } }
            infos.map { it.filePath } should containExactly(testResultFile.absolutePath)
            controller.openResultDialog.isAwaiting shouldBe false
        }

        "not open a result if the dialog is cancelled" {
            val controller = WorkbenchController()

            controller.loadResult()
            controller.openResultDialog.onResult(null)

            // The dialog state is reset asynchronously when the request is resumed.
            eventually(30.seconds) { controller.openResultDialog.isAwaiting shouldBe false }
            controller.ortModels.value should beEmpty()
        }

        "not replace a pending request if it is called again" {
            val controller = WorkbenchController()

            val firstRequest = controller.loadResult()
            val secondRequest = controller.loadResult()
            controller.openResultDialog.onResult(null)

            secondRequest.isCompleted shouldBe true
            withTimeout(30.seconds) { firstRequest.join() }
        }
    }

    "ortModelInfos" should {
        "contain the infos of the loaded results" {
            val otherResultFile = tempfile(suffix = ".yml").also { testResultFile.copyTo(it, overwrite = true) }
            val controller = WorkbenchController()

            controller.openOrtResult(testResultFile)
            controller.openOrtResult(otherResultFile)

            // The infos are updated asynchronously, so wait until both contain the file path.
            val infos = controller.ortModelInfos.awaitValue { infos -> infos.count { it.filePath.isNotEmpty() } == 2 }
            infos.map { it.filePath } should containExactly(testResultFile.absolutePath, otherResultFile.absolutePath)
        }
    }
})
