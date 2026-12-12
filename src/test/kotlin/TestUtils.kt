package org.ossreviewtoolkit.workbench

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

import io.kotest.matchers.shouldBe

import java.io.File

import kotlin.time.Duration.Companion.seconds

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.workbench.model.OrtApiState
import org.ossreviewtoolkit.workbench.model.OrtModel
import org.ossreviewtoolkit.workbench.model.OrtModelInfo
import org.ossreviewtoolkit.workbench.model.WorkbenchSettings

/** The ORT result used by the tests, see `src/test/resources`. */
val testResultFile = getResourceFile("/ort-result.yml")

/**
 * The ORT configuration directory used by the tests. Its resolutions and package configurations only take effect if
 * the "Use only resolved configuration" switch is turned off.
 */
val testConfigDir = getResourceFile("/config")

/** The identifiers of the project and the packages in the [testResultFile]. */
val appId = Identifier("Maven:org.example:app:1.0")
val libAId = Identifier("Maven:org.example:lib-a:1.0")
val libBId = Identifier("Maven:org.example:lib-b:1.0")
val libCId = Identifier("Maven:org.example:lib-c:1.0")

private fun getResourceFile(path: String) = File(checkNotNull(OrtModel::class.java.getResource(path)).toURI())

/** Create an [OrtModel] that uses the [testConfigDir], load the [testResultFile], and wait until it is processed. */
suspend fun createTestOrtModel(): OrtModel {
    val ortModel = OrtModel(MutableStateFlow(WorkbenchSettings(ortConfigDir = testConfigDir.invariantSeparatorsPath)))

    ortModel.loadOrtResult(testResultFile) shouldBe true
    ortModel.state.awaitValue { it == OrtApiState.READY }

    return ortModel
}

/**
 * Wait until the info of this model describes the loaded result [file] and return it. The info is updated
 * asynchronously while the result is loaded, so it can still be a placeholder or lack the projects after loading.
 */
suspend fun OrtModel.awaitLoadedInfo(file: File = testResultFile): OrtModelInfo {
    val info = info.awaitValue {
        it != null && it.filePath == file.absolutePath && it.projectsByPackageManager.isNotEmpty()
    }

    return checkNotNull(info)
}

/** Wait until this flow emits a value that matches the [predicate] and return it. Fail if this takes too long. */
suspend fun <T> Flow<T>.awaitValue(predicate: (T) -> Boolean): T = withTimeout(30.seconds) { first(predicate) }

/**
 * Wait until this flow emits a value of type [R] that matches the [predicate] and return it. Fail if this takes too
 * long.
 */
suspend inline fun <reified R> Flow<*>.awaitValueOfType(crossinline predicate: (R) -> Boolean = { true }): R =
    awaitValue { it is R && predicate(it) } as R

/** A view model without any state, to check when a [ViewModelStore] clears its view models. */
class TestViewModel : ViewModel()

/** Create a [TestViewModel] in this [ViewModelStore]. */
fun ViewModelStore.createTestViewModel(): TestViewModel =
    ViewModelProvider.create(this, viewModelFactory { initializer { TestViewModel() } })[TestViewModel::class]
