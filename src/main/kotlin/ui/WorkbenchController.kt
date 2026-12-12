package org.ossreviewtoolkit.workbench.ui

import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.fasterxml.jackson.module.kotlin.registerKotlinModule

import java.io.File
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import org.ossreviewtoolkit.utils.common.enumSetOf
import org.ossreviewtoolkit.utils.common.safeMkdirs
import org.ossreviewtoolkit.utils.ort.ortDataDirectory
import org.ossreviewtoolkit.workbench.model.OrtApiState
import org.ossreviewtoolkit.workbench.model.OrtModel
import org.ossreviewtoolkit.workbench.model.OrtModelInfo
import org.ossreviewtoolkit.workbench.model.WorkbenchSettings
import org.ossreviewtoolkit.workbench.state.DialogState
import org.ossreviewtoolkit.workbench.ui.navigation.ResultNavigation

private const val ORT_WORKBENCH_CONFIG_DIRNAME = "workbench"
private const val ORT_WORKBENCH_CONFIG_FILENAME = "settings.yml"

class WorkbenchController {
    companion object {
        private val settingsMapper =
            YAMLMapper(YAMLFactory().disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)).apply {
                registerKotlinModule()
            }
    }

    private val scope = CoroutineScope(Dispatchers.Default)

    /** Serializes the updates of the settings file. */
    private val settingsMutex = Mutex()

    private val settingsFile =
        ortDataDirectory.resolve(ORT_WORKBENCH_CONFIG_DIRNAME).resolve(ORT_WORKBENCH_CONFIG_FILENAME)

    private val _settings = MutableStateFlow(WorkbenchSettings.default())
    val settings: StateFlow<WorkbenchSettings> = _settings

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _ortModels = MutableStateFlow(emptyList<OrtModel>())
    val ortModels: StateFlow<List<OrtModel>> = _ortModels

    private val _ortModel = MutableStateFlow<OrtModel?>(null)
    val ortModel: StateFlow<OrtModel?> = _ortModel

    /** The infos of the [ortModels] that are available, in the same order. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val ortModelInfos: StateFlow<List<OrtModelInfo>> = _ortModels.flatMapLatest { ortModels ->
        // Combining an empty list of flows emits nothing, so emit the empty list explicitly.
        if (ortModels.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(ortModels.map { it.info }) { infos -> infos.filterNotNull() }
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val navigations = ConcurrentHashMap<OrtModel, ResultNavigation>()

    /** The absolute paths of the result files of the [ortModels], known before the results are loaded. */
    private val ortResultFilePaths = ConcurrentHashMap<OrtModel, String>()

    val openResultDialog = DialogState<Path?>()

    init {
        scope.launch { loadSettings() }
    }

    /**
     * Ask for an ORT result file with the [openResultDialog] and open it. Do nothing if the dialog is already open or a
     * result is being loaded. Must be called from the UI thread. Return the job of the request, which completes when
     * the request is done.
     */
    fun loadResult(): Job {
        // Start undispatched, so that the checks and the opening of the dialog happen before this function returns.
        // Otherwise, another call could open the dialog again before this call opened it.
        return scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val isNotLoadingFile = ortModels.value.none {
                it.state.value in enumSetOf(OrtApiState.LOADING_RESULT, OrtApiState.PROCESSING_RESULT)
            }

            if (isNotLoadingFile && !openResultDialog.isAwaiting) {
                val path = openResultDialog.awaitResult()
                if (path != null) openOrtResult(path.toFile())
            }
        }
    }

    /** Open the ORT result [files] one after another, without waiting for them to be loaded. */
    fun openOrtResults(files: List<File>) {
        scope.launch { files.forEach { openOrtResult(it) } }
    }

    suspend fun openOrtResult(file: File) {
        val filePath = file.absolutePath
        val previousOrtModel = ortModel.value
        val newOrtModel = OrtModel(settings)
        ortResultFilePaths[newOrtModel] = filePath
        navigations[newOrtModel] = ResultNavigation()

        // Check for the file and add the new model in one atomic update, so that the file is only opened once, also if
        // it is opened again while it is still loading. Find the matching model in the same update, as it could be
        // closed before a later lookup.
        var matchingModel: OrtModel? = null

        _ortModels.update { ortModels ->
            matchingModel = ortModels.find { ortResultFilePaths[it] == filePath }
            if (matchingModel == null) ortModels + newOrtModel else ortModels
        }

        matchingModel?.let {
            // If the file is already open, do not load it again but switch the selected model.
            release(newOrtModel)
            _ortModel.value = it
            return
        }

        _error.value = null
        _ortModel.value = newOrtModel

        if (!newOrtModel.loadOrtResult(file)) {
            // Do not keep models for files that could not be loaded, but show the error instead.
            _error.value = newOrtModel.error.value
            _ortModels.update { it - newOrtModel }

            // Only change the selection if no other model was selected in the meantime, e.g. by another concurrent
            // load, and only restore the previous model if it was not removed in the meantime.
            _ortModel.compareAndSet(
                expect = newOrtModel,
                update = previousOrtModel?.takeIf { it in _ortModels.value } ?: _ortModels.value.lastOrNull()
            )

            release(newOrtModel)
        }
    }

    /** Release the resources of the [ortModel], which must not be in the [ortModels] anymore. */
    private fun release(ortModel: OrtModel) {
        ortResultFilePaths.remove(ortModel)
        navigations.remove(ortModel)?.close()
        ortModel.close()
    }

    /** Return the navigation of the [ortModel], or null if it was closed. */
    fun getNavigation(ortModel: OrtModel): ResultNavigation? = navigations[ortModel]

    fun clearError() {
        _error.value = null
    }

    suspend fun updateSettings(settings: WorkbenchSettings) {
        settingsMutex.withLock {
            withContext(Dispatchers.IO + NonCancellable) {
                _settings.value = settings
                saveSettings(settings)
            }
        }
    }

    private fun loadSettings() {
        val settings = settingsFile.takeIf { it.isFile }?.let { file ->
            runCatching { settingsMapper.readValue<WorkbenchSettings>(file) }.onFailure {
                // Keep the invalid file so that it can be fixed manually, but continue with the default settings.
                _error.value = "Could not load settings from ${file.absolutePath}, using the defaults: ${it.message}"
            }.getOrNull()
        } ?: WorkbenchSettings.default()

        _settings.value = settings

        if (!settingsFile.exists()) {
            saveSettings(settings)
        }
    }

    private fun saveSettings(settings: WorkbenchSettings) {
        runCatching {
            settingsFile.parentFile.safeMkdirs()
            settingsMapper.writeValue(settingsFile, settings)
        }.onFailure {
            _error.value = "Could not save settings at ${settingsFile.absolutePath}: ${it.message}"
        }
    }

    fun selectOrtModel(ortModelInfo: OrtModelInfo) {
        ortModels.value.find { it.info.value == ortModelInfo }?.let { _ortModel.value = it }
    }

    /** Close the result with the [ortModelInfo]. Must be called from the UI thread, as it closes its navigation. */
    fun closeOrtModel(ortModelInfo: OrtModelInfo) {
        val closedOrtModel = ortModels.value.find { it.info.value == ortModelInfo } ?: return

        _ortModels.update { it - closedOrtModel }
        release(closedOrtModel)

        // Only change the selection if the closed model is still selected.
        _ortModel.compareAndSet(expect = closedOrtModel, update = _ortModels.value.firstOrNull())
    }
}
