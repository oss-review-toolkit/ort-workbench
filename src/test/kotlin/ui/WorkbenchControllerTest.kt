package org.ossreviewtoolkit.workbench.ui

import androidx.lifecycle.viewModelScope

import io.kotest.assertions.nondeterministic.eventually
import io.kotest.core.spec.style.WordSpec
import io.kotest.engine.spec.tempfile
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.collections.haveSize
import io.kotest.matchers.collections.shouldBeSingle
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

import java.io.File

import kotlin.time.Duration.Companion.seconds

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

import org.ossreviewtoolkit.workbench.awaitLoadedInfo
import org.ossreviewtoolkit.workbench.awaitValue
import org.ossreviewtoolkit.workbench.createTestViewModel
import org.ossreviewtoolkit.workbench.model.OrtModel
import org.ossreviewtoolkit.workbench.testResultFile

class WorkbenchControllerTest : WordSpec({
    /** Return a copy of the [testResultFile] that is deleted after the test. */
    fun tempResultFile() = tempfile(suffix = ".yml").also { testResultFile.copyTo(it, overwrite = true) }

    "closeOrtModel()" should {
        "close the view models of the result" {
            val controller = WorkbenchController()
            controller.openOrtResult(testResultFile)
            val ortModel = controller.ortModel.value.shouldNotBeNull()
            val navigation = controller.getNavigation(ortModel).shouldNotBeNull()
            val viewModel = navigation.viewModelStore.createTestViewModel()

            controller.closeOrtModel(ortModel.awaitLoadedInfo())

            viewModel.viewModelScope.isActive shouldBe false
        }

        "select the first remaining result if the selected result is closed" {
            val controller = WorkbenchController()
            val (firstOrtModel, secondOrtModel) = controller.openTwoResults(tempResultFile())

            controller.closeOrtModel(secondOrtModel.info.value.shouldNotBeNull())

            controller.ortModels.value should containExactly(firstOrtModel)
            controller.ortModel.value shouldBe firstOrtModel
        }

        "keep the selection if another result is closed" {
            val controller = WorkbenchController()
            val (firstOrtModel, secondOrtModel) = controller.openTwoResults(tempResultFile())

            controller.closeOrtModel(firstOrtModel.info.value.shouldNotBeNull())

            controller.ortModels.value should containExactly(secondOrtModel)
            controller.ortModel.value shouldBe secondOrtModel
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

    "selectOrtModel()" should {
        "select the result with the info" {
            val controller = WorkbenchController()
            val (firstOrtModel, _) = controller.openTwoResults(tempResultFile())

            controller.selectOrtModel(firstOrtModel.info.value.shouldNotBeNull())

            controller.ortModel.value shouldBe firstOrtModel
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

    "openOrtResult()" should {
        "select the open result if the file is opened again" {
            val controller = WorkbenchController()
            val (firstOrtModel, _) = controller.openTwoResults(tempResultFile())

            controller.openOrtResult(testResultFile)

            controller.ortModels.value should haveSize(2)
            controller.ortModel.value shouldBe firstOrtModel
        }

        "open a file only once if it is opened again while it is loading" {
            val controller = WorkbenchController()

            coroutineScope {
                launch { controller.openOrtResult(testResultFile) }
                launch { controller.openOrtResult(testResultFile) }
            }

            controller.ortModels.value.shouldBeSingle() shouldBe controller.ortModel.value
        }
    }

    "openOrtResults()" should {
        "open all files" {
            val otherResultFile = tempResultFile()
            val controller = WorkbenchController()

            controller.openOrtResults(listOf(testResultFile, otherResultFile))

            val infos = controller.ortModelInfos.awaitValue { infos -> infos.count { it.filePath.isNotEmpty() } == 2 }
            infos.map { it.filePath } should containExactly(testResultFile.absolutePath, otherResultFile.absolutePath)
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

/**
 * Open the [testResultFile] and [otherResultFile] and wait until their infos are available. Return the models in the
 * order they were opened.
 */
private suspend fun WorkbenchController.openTwoResults(otherResultFile: File): Pair<OrtModel, OrtModel> {
    openOrtResult(testResultFile)
    openOrtResult(otherResultFile)

    val (firstOrtModel, secondOrtModel) = ortModels.value

    // Wait for the infos of the loaded files, as the infos are updated asynchronously and are looked up by equality.
    firstOrtModel.awaitLoadedInfo(testResultFile)
    secondOrtModel.awaitLoadedInfo(otherResultFile)

    return firstOrtModel to secondOrtModel
}
