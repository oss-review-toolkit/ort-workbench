package org.ossreviewtoolkit.workbench.ui.packagedetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.workbench.model.OrtApi
import org.ossreviewtoolkit.workbench.model.OrtModel

class PackageDetailsViewModel(ortModel: OrtModel, private val pkgId: Identifier) : ViewModel() {
    // Compute the initial state synchronously, so that the screen does not show an empty frame first.
    val state: StateFlow<PackageDetailsState> = ortModel.api
        .map { createState(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, createState(ortModel.api.value))

    private fun createState(api: OrtApi) =
        PackageDetailsState(
            PackageInfo(
                id = pkgId,
                pkg = api.getCuratedPackageOrProject(pkgId),
                project = api.getProject(pkgId),
                license = api.getResolvedLicense(pkgId)
            )
        )
}
