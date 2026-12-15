package org.ossreviewtoolkit.workbench.ui.dependencies

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import org.ossreviewtoolkit.model.CuratedPackage
import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.model.Issue
import org.ossreviewtoolkit.model.Package
import org.ossreviewtoolkit.model.PackageLinkage
import org.ossreviewtoolkit.model.Project
import org.ossreviewtoolkit.model.Scope
import org.ossreviewtoolkit.model.licenses.ResolvedLicenseInfo
import org.ossreviewtoolkit.workbench.composables.tree.TreeNode
import org.ossreviewtoolkit.workbench.composables.tree.TreeState

sealed interface DependenciesState {
    data object Loading : DependenciesState

    data class Error(val message: String) : DependenciesState

    class Success(rootNodes: List<TreeNode<DependencyTreeItem>>) : DependenciesState {
        var search by mutableStateOf("")
            private set

        var searchCurrentHit by mutableStateOf(-1)
            private set

        private val _searchHits = mutableStateListOf<Int>()
        val searchHits: List<Int> = _searchHits

        val treeState: TreeState<DependencyTreeItem> = TreeState(rootNodes)

        fun selectNextSearchHit() {
            if (searchHits.isEmpty()) searchCurrentHit = -1 else searchCurrentHit++

            if (searchCurrentHit >= searchHits.size) searchCurrentHit = 0

            if (searchCurrentHit > -1) {
                treeState.expandItem(searchHits[searchCurrentHit])
                treeState.selectItem(searchHits[searchCurrentHit], isAutoSelected = true)
            }
        }

        fun selectPreviousSearchHit() {
            if (searchHits.isEmpty()) searchCurrentHit = -1 else searchCurrentHit--

            if (searchCurrentHit < 0) searchCurrentHit = searchHits.size - 1

            if (searchCurrentHit > -1) {
                treeState.expandItem(searchHits[searchCurrentHit])
                treeState.selectItem(searchHits[searchCurrentHit], isAutoSelected = true)
            }
        }

        /**
         * Replace the nodes of the tree and find the hits of the current [search] in the new nodes. The selected item
         * stays the current hit if it is still a hit, otherwise there is no current hit until the next or previous
         * hit is selected.
         */
        fun updateNodes(rootNodes: List<TreeNode<DependencyTreeItem>>) {
            treeState.updateNodes(rootNodes)
            findSearchHits()

            searchCurrentHit = treeState.selectedItem?.let { searchHits.indexOf(it.index) } ?: -1
        }

        fun updateSearch(search: String) {
            this.search = search
            findSearchHits()

            searchCurrentHit = if (_searchHits.isEmpty()) -1 else 0

            if (searchCurrentHit >= 0) {
                val item = treeState.items[searchHits[searchCurrentHit]]
                treeState.expandItem(item.index)
                treeState.selectItem(item, isAutoSelected = true)
            }
        }

        private fun findSearchHits() {
            _searchHits.clear()

            if (search.isNotBlank()) {
                val trimmedSearch = search.trim()

                _searchHits += treeState.items.mapIndexedNotNull { index, item ->
                    if (item.node.value.name.contains(trimmedSearch, ignoreCase = true)) index else null
                }
            }
        }
    }
}

sealed interface DependencyTreeItem {
    val name: String
}

class DependencyTreeProject(
    val project: Project,
    val linkage: PackageLinkage,
    val issues: List<Issue>,
    val resolvedLicense: ResolvedLicenseInfo
) : DependencyTreeItem {
    override val name = project.id.toCoordinates()
}

class DependencyTreeScope(val project: Project, val scope: Scope) : DependencyTreeItem {
    override val name = scope.name
}

class DependencyTreePackage(
    val id: Identifier,
    val uncuratedPackage: Package,
    val curatedPackage: CuratedPackage,
    val linkage: PackageLinkage,
    val issues: List<Issue>,
    val resolvedLicense: ResolvedLicenseInfo?
) : DependencyTreeItem {
    override val name = id.toCoordinates()
}

class DependencyTreeError(
    val id: Identifier,
    val message: String
) : DependencyTreeItem {
    override val name = id.toCoordinates()
}
