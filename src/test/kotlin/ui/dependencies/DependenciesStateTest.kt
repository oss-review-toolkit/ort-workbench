package org.ossreviewtoolkit.workbench.ui.dependencies

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.contain
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNot

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.workbench.composables.tree.TreeItem
import org.ossreviewtoolkit.workbench.composables.tree.TreeNode

class DependenciesStateTest : WordSpec({
    "updateSearch()" should {
        "find all items whose name contains the search term" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch("leaf")

            state.searchHits should containExactly(1, 3)
        }

        "ignore the case of the search term" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch("LEAF")

            state.searchHits should containExactly(1, 3)
        }

        "ignore leading and trailing whitespace of the search term" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch("  leaf-y ")

            state.search shouldBe "  leaf-y "
            state.searchHits should containExactly(3)
        }

        "find no items for a blank search term" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch(" ")

            state.searchHits should beEmpty()
            state.searchCurrentHit shouldBe -1
        }

        "select and reveal the first hit" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch("leaf")

            state.searchCurrentHit shouldBe 0
            state.treeState.selectedItem?.key shouldBe LEAF_X
            state.treeState.isItemAutoSelected shouldBe true
            state.treeState.visibleItems.keys() should contain(LEAF_X)
        }

        "not reveal the other hits" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch("leaf")

            state.treeState.visibleItems.keys() shouldNot contain(LEAF_Y)
        }

        "replace the hits of the previous search" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")
            state.selectNextSearchHit()

            state.updateSearch("root-b")

            state.searchHits should containExactly(2)
            state.searchCurrentHit shouldBe 0
            state.treeState.selectedItem?.key shouldBe ROOT_B
        }

        "not select anything if there is no hit" {
            val state = DependenciesState.Success(createTree())

            state.updateSearch("missing")

            state.searchCurrentHit shouldBe -1
            state.treeState.selectedItem shouldBe null
        }

        "keep the selected item of the previous search if there is no hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.updateSearch("missing")

            state.searchHits should beEmpty()
            state.searchCurrentHit shouldBe -1
            state.treeState.selectedItem?.key shouldBe LEAF_X
        }
    }

    "selectNextSearchHit()" should {
        "select and reveal the next hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.selectNextSearchHit()

            state.searchCurrentHit shouldBe 1
            state.treeState.selectedItem?.key shouldBe LEAF_Y
            state.treeState.isItemAutoSelected shouldBe true
            state.treeState.visibleItems.keys() should contain(LEAF_Y)
        }

        "wrap around to the first hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.selectNextSearchHit()
            state.selectNextSearchHit()

            state.searchCurrentHit shouldBe 0
            state.treeState.selectedItem?.key shouldBe LEAF_X
        }

        "reveal a hit again after its parent was collapsed" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")
            state.treeState.toggleExpanded(state.treeState.items[0])

            state.selectNextSearchHit()
            state.selectNextSearchHit()

            state.treeState.selectedItem?.key shouldBe LEAF_X
            state.treeState.visibleItems.keys() should contain(LEAF_X)
        }

        "not select anything if there is no hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("missing")

            state.selectNextSearchHit()

            state.searchCurrentHit shouldBe -1
            state.treeState.selectedItem shouldBe null
        }

        "not select anything if there was no search" {
            val state = DependenciesState.Success(createTree())

            state.selectNextSearchHit()

            state.searchCurrentHit shouldBe -1
            state.treeState.selectedItem shouldBe null
        }
    }

    "selectPreviousSearchHit()" should {
        "wrap around to the last hit and reveal it" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.selectPreviousSearchHit()

            state.searchCurrentHit shouldBe 1
            state.treeState.selectedItem?.key shouldBe LEAF_Y
            state.treeState.isItemAutoSelected shouldBe true
            state.treeState.visibleItems.keys() should contain(LEAF_Y)
        }

        "select and reveal the previous hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")
            state.selectNextSearchHit()
            state.treeState.toggleExpanded(state.treeState.items[0])

            state.selectPreviousSearchHit()

            state.searchCurrentHit shouldBe 0
            state.treeState.selectedItem?.key shouldBe LEAF_X
            state.treeState.visibleItems.keys() should contain(LEAF_X)
        }

        "reveal the hit and not the item at the index of the hit" {
            // The hits are the items 2 and 5, so the hit indices 0 and 1 differ from the item indices.
            val state = DependenciesState.Success(createDeepTree())
            state.updateSearch("deep")

            state.selectPreviousSearchHit()

            state.searchCurrentHit shouldBe 1
            state.treeState.selectedItem?.key shouldBe DEEP_Y
            state.treeState.visibleItems.keys() should contain(DEEP_Y)
        }

        "not select anything if there is no hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("missing")

            state.selectPreviousSearchHit()

            state.searchCurrentHit shouldBe -1
            state.treeState.selectedItem shouldBe null
            state.treeState.visibleItems.keys() shouldNot contain(LEAF_X)
        }

        "not select anything if there was no search" {
            val state = DependenciesState.Success(createTree())

            state.selectPreviousSearchHit()

            state.searchCurrentHit shouldBe -1
            state.treeState.selectedItem shouldBe null
        }
    }

    "updateNodes()" should {
        "find the hits of the current search in the new nodes" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.updateNodes(listOf(node("root-b", node("leaf-y"))))

            state.searchHits should containExactly(1)
            state.treeState.selectedItem shouldBe null
            state.searchCurrentHit shouldBe -1
        }

        "keep the selected item as the current hit if it is still a hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")
            state.selectNextSearchHit()

            state.updateNodes(listOf(node("root-b", node("leaf-y")), node("root-c", node("leaf-z"))))

            state.searchHits should containExactly(1, 3)
            state.searchCurrentHit shouldBe 0
            state.treeState.selectedItem?.key shouldBe LEAF_Y
        }

        "select and reveal the hits in the new nodes" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.updateNodes(listOf(node("root-b", node("leaf-y")), node("root-c", node("leaf-z"))))
            state.selectNextSearchHit()
            state.selectNextSearchHit()

            state.searchCurrentHit shouldBe 1
            state.treeState.selectedItem?.key shouldBe "root-c|leaf-z"
            state.treeState.visibleItems.keys() should contain("root-c|leaf-z")
        }

        "select the last hit in the new nodes as the previous hit" {
            val state = DependenciesState.Success(createTree())
            state.updateSearch("leaf")

            state.updateNodes(listOf(node("root-b", node("leaf-y"))))
            state.selectPreviousSearchHit()

            state.searchCurrentHit shouldBe 0
            state.treeState.selectedItem?.key shouldBe LEAF_Y
            state.treeState.visibleItems.keys() should contain(LEAF_Y)
        }

        "find no hits if there is no search" {
            val state = DependenciesState.Success(createTree())

            state.updateNodes(listOf(node("root-b", node("leaf-y"))))

            state.searchHits should beEmpty()
            state.searchCurrentHit shouldBe -1
        }
    }
})

private const val ROOT_B = "root-b"
private const val LEAF_X = "root-a|leaf-x"
private const val LEAF_Y = "root-b|leaf-y"
private const val DEEP_Y = "root-b|middle-b|deep-y"

/**
 * Create a tree with two collapsed roots that have one child each, which results in these item indices:
 *
 * 0. root-a
 * 1. root-a|leaf-x
 * 2. root-b
 * 3. root-b|leaf-y
 */
private fun createTree() = listOf(node("root-a", node("leaf-x")), node("root-b", node("leaf-y")))

/**
 * Create a tree with two collapsed roots that have one grandchild each, which results in these item indices:
 *
 * 0. root-a
 * 1. root-a|middle-a
 * 2. root-a|middle-a|deep-x
 * 3. root-b
 * 4. root-b|middle-b
 * 5. root-b|middle-b|deep-y
 */
private fun createDeepTree() =
    listOf(node("root-a", node("middle-a", node("deep-x"))), node("root-b", node("middle-b", node("deep-y"))))

private fun node(name: String, vararg children: TreeNode<DependencyTreeItem>) =
    TreeNode<DependencyTreeItem>(
        value = DependencyTreeError(Identifier("Maven:org.example:$name:1.0"), "Not found."),
        key = name,
        children = children.toList()
    )

private fun List<TreeItem<*>>.keys() = map { it.key }
