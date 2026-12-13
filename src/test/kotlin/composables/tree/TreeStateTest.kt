package org.ossreviewtoolkit.workbench.composables.tree

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.collections.haveSize
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNot
import io.kotest.matchers.types.beTheSameInstanceAs

class TreeStateTest : WordSpec({
    "The constructor" should {
        "create an item for each node in depth-first order" {
            val state = TreeState(createTree())

            state.items.map { it.key } should containExactly(ROOT_A, A1, A1_X, ROOT_B, B1)
            state.items.map { it.index } should containExactly(0, 1, 2, 3, 4)
            state.items.map { it.level } should containExactly(0, 1, 2, 0, 1)
            state.items.map { it.node.value } should containExactly("root-a", "a1", "x", "root-b", "b1")
        }

        "show only the roots if the items start collapsed" {
            val state = TreeState(createTree())

            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B)
            state.items.none { it.expanded } shouldBe true
        }

        "show all items if the items start expanded" {
            val state = TreeState(createTree(), startExpanded = true)

            state.visibleItems.keys() should containExactly(ROOT_A, A1, A1_X, ROOT_B, B1)
            state.items.all { it.expanded } shouldBe true
        }

        "not select an item" {
            val state = TreeState(createTree())

            state.selectedItem shouldBe null
            state.isItemAutoSelected shouldBe false
        }

        "create no items for an empty tree" {
            val state = TreeState(emptyList<TreeNode<String>>())

            state.items should beEmpty()
            state.visibleItems should beEmpty()
        }
    }

    "toggleExpanded()" should {
        "show the children of an expanded item" {
            val state = TreeState(createTree())

            state.toggleExpanded(state.item(ROOT_A))

            state.item(ROOT_A).expanded shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, A1, ROOT_B)
        }

        "hide all descendants of a collapsed item" {
            val state = TreeState(createTree(), startExpanded = true)

            state.toggleExpanded(state.item(ROOT_A))

            state.item(ROOT_A).expanded shouldBe false
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B, B1)
        }

        "keep the expansion of the descendants of a collapsed item" {
            val state = TreeState(createTree(), startExpanded = true)

            state.toggleExpanded(state.item(ROOT_A))
            state.toggleExpanded(state.item(ROOT_A))

            state.item(A1).expanded shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, A1, A1_X, ROOT_B, B1)
        }

        "select the collapsed item if the selected item is one of its descendants" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(A1_X), isAutoSelected = true)

            state.toggleExpanded(state.item(ROOT_A))

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
            state.isItemAutoSelected shouldBe false
        }

        "keep the selected item if it is not a descendant of the collapsed item" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(B1), isAutoSelected = false)

            state.toggleExpanded(state.item(ROOT_A))

            state.selectedItem should beTheSameInstanceAs(state.item(B1))
        }

        "keep the selected item if it is the collapsed item" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(A1), isAutoSelected = false)

            state.toggleExpanded(state.item(A1))

            state.selectedItem should beTheSameInstanceAs(state.item(A1))
        }

        "keep the selected item if an item is expanded" {
            val state = TreeState(createTree())
            state.selectItem(state.item(A1_X), isAutoSelected = false)

            state.toggleExpanded(state.item(ROOT_A))

            state.selectedItem should beTheSameInstanceAs(state.item(A1_X))
        }

        "continue after the collapsed item when the next item is selected" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(A1), isAutoSelected = false)

            state.toggleExpanded(state.item(ROOT_A))
            state.selectNextItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
        }

        "expand an item without children" {
            val state = TreeState(createTree())

            state.toggleExpanded(state.item(ROOT_A))
            state.toggleExpanded(state.item(A1))
            state.toggleExpanded(state.item(A1_X))

            state.item(A1_X).expanded shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, A1, A1_X, ROOT_B)
        }
    }

    "expandItem()" should {
        "expand all ancestors of the item so that it becomes visible" {
            val state = TreeState(createTree())

            state.expandItem(state.item(A1_X).index)

            state.item(ROOT_A).expanded shouldBe true
            state.item(A1).expanded shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, A1, A1_X, ROOT_B)
        }

        "not expand the item itself" {
            val state = TreeState(createTree())

            state.expandItem(state.item(A1).index)

            state.item(A1).expanded shouldBe false
            state.visibleItems.keys() should containExactly(ROOT_A, A1, ROOT_B)
        }

        "not expand other items" {
            val state = TreeState(createTree())

            state.expandItem(state.item(B1).index)

            state.item(ROOT_A).expanded shouldBe false
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B, B1)
        }

        "do nothing for a root item" {
            val state = TreeState(createTree())

            state.expandItem(state.item(ROOT_B).index)

            state.items.none { it.expanded } shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B)
        }

        "do nothing for an invalid index" {
            val state = TreeState(createTree())

            state.expandItem(-1)
            state.expandItem(5)

            state.items.none { it.expanded } shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B)
        }
    }

    "selectItem()" should {
        "select the item" {
            val state = TreeState(createTree())

            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.isItemAutoSelected shouldBe false
        }

        "remember whether the item was selected automatically" {
            val state = TreeState(createTree())

            state.selectItem(state.item(ROOT_B), isAutoSelected = true)

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.isItemAutoSelected shouldBe true
        }

        "select the item with the index" {
            val state = TreeState(createTree())

            state.selectItem(state.item(B1).index, isAutoSelected = false)

            state.selectedItem should beTheSameInstanceAs(state.item(B1))
        }

        "do nothing for an invalid index" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.selectItem(5, isAutoSelected = false)

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
        }

        "deselect the selected item if it is selected again manually" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = true)

            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.selectedItem shouldBe null
            state.isItemAutoSelected shouldBe false
        }

        "keep the selected item if it is selected again automatically" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.selectItem(state.item(ROOT_B), isAutoSelected = true)

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.isItemAutoSelected shouldBe true
        }

        "not expand the ancestors of the item" {
            val state = TreeState(createTree())

            state.selectItem(state.item(A1_X), isAutoSelected = false)

            state.selectedItem should beTheSameInstanceAs(state.item(A1_X))
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B)
        }
    }

    "selectNextItem()" should {
        "select the first visible item if no item is selected" {
            val state = TreeState(createTree())

            state.selectNextItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
        }

        "select the next visible item" {
            val state = TreeState(createTree())
            state.toggleExpanded(state.item(ROOT_A))
            state.selectItem(state.item(A1), isAutoSelected = false)

            state.selectNextItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
        }

        "wrap around to the first visible item" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.selectNextItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
        }

        "select the first visible item if the selected item is hidden" {
            val state = TreeState(createTree())
            state.selectItem(state.item(B1), isAutoSelected = false)

            state.selectNextItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
        }

        "not treat the item as selected automatically" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_A), isAutoSelected = true)

            state.selectNextItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.isItemAutoSelected shouldBe false
        }

        "do nothing for an empty tree" {
            val state = TreeState(emptyList<TreeNode<String>>())

            state.selectNextItem()

            state.selectedItem shouldBe null
        }
    }

    "selectPreviousItem()" should {
        "select the last visible item if no item is selected" {
            val state = TreeState(createTree())

            state.selectPreviousItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
        }

        "select the previous visible item" {
            val state = TreeState(createTree())
            state.toggleExpanded(state.item(ROOT_A))
            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.selectPreviousItem()

            state.selectedItem should beTheSameInstanceAs(state.item(A1))
        }

        "wrap around to the last visible item" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_A), isAutoSelected = false)

            state.selectPreviousItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
        }

        "not treat the item as selected automatically" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = true)

            state.selectPreviousItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
            state.isItemAutoSelected shouldBe false
        }

        "select the last visible item if the selected item is hidden" {
            val state = TreeState(createTree())
            state.selectItem(state.item(A1), isAutoSelected = false)

            state.selectPreviousItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
        }

        "do nothing for an empty tree" {
            val state = TreeState(emptyList<TreeNode<String>>())

            state.selectPreviousItem()

            state.selectedItem shouldBe null
        }
    }

    "expandSelectedItem()" should {
        "expand the selected item" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_A), isAutoSelected = false)

            state.expandSelectedItem()

            state.item(ROOT_A).expanded shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, A1, ROOT_B)
        }

        "keep an expanded item expanded" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(ROOT_A), isAutoSelected = false)

            state.expandSelectedItem()

            state.item(ROOT_A).expanded shouldBe true
        }

        "do nothing if no item is selected" {
            val state = TreeState(createTree())

            state.expandSelectedItem()

            state.items.none { it.expanded } shouldBe true
        }
    }

    "collapseSelectedItem()" should {
        "collapse the selected item" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(ROOT_A), isAutoSelected = false)

            state.collapseSelectedItem()

            state.item(ROOT_A).expanded shouldBe false
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B, B1)
        }

        "select the parent of a collapsed item" {
            val state = TreeState(createTree())
            state.toggleExpanded(state.item(ROOT_A))
            state.selectItem(state.item(A1), isAutoSelected = false)

            state.collapseSelectedItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
            state.item(A1).expanded shouldBe false
            state.item(ROOT_A).expanded shouldBe true
        }

        "select the parent of an item without children" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(B1), isAutoSelected = false)

            state.collapseSelectedItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.item(ROOT_B).expanded shouldBe true
        }

        "not treat the parent as selected automatically" {
            val state = TreeState(createTree(), startExpanded = true)
            state.selectItem(state.item(B1), isAutoSelected = true)

            state.collapseSelectedItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.isItemAutoSelected shouldBe false
        }

        "keep a collapsed root item selected and collapsed" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_A), isAutoSelected = false)

            state.collapseSelectedItem()

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_A))
            state.item(ROOT_A).expanded shouldBe false
        }

        "do nothing if no item is selected" {
            val state = TreeState(createTree(), startExpanded = true)

            state.collapseSelectedItem()

            state.items.all { it.expanded } shouldBe true
        }
    }

    "updateNodes()" should {
        "create the items for the new nodes" {
            val state = TreeState(createTree())

            state.updateNodes(listOf(node("root-b", node("b2")), node("root-c")))

            state.items.map { it.key } should containExactly(ROOT_B, "root-b|b2", "root-c")
            state.items.map { it.index } should containExactly(0, 1, 2)
            state.visibleItems.keys() should containExactly(ROOT_B, "root-c")
        }

        "keep the expansion of the items with the same key" {
            val state = TreeState(createTree())
            state.toggleExpanded(state.item(ROOT_B))

            state.updateNodes(createTree())

            state.item(ROOT_A).expanded shouldBe false
            state.item(ROOT_B).expanded shouldBe true
            state.visibleItems.keys() should containExactly(ROOT_A, ROOT_B, B1)
        }

        "collapse new items even if the state was created with expanded items" {
            val state = TreeState(createTree(), startExpanded = true)

            state.updateNodes(createTree() + node("root-c", node("c1")))

            state.item(ROOT_A).expanded shouldBe true
            state.item("root-c").expanded shouldBe false
            state.visibleItems.keys() should containExactly(ROOT_A, A1, A1_X, ROOT_B, B1, "root-c")
        }

        "identify the items by the keys of all their ancestors" {
            val state = TreeState(listOf(node("root-a", node("child")), node("root-b", node("child"))))
            state.toggleExpanded(state.item("root-a|child"))

            state.updateNodes(listOf(node("root-a", node("child")), node("root-b", node("child"))))

            state.item("root-a|child").expanded shouldBe true
            state.item("root-b|child").expanded shouldBe false
        }

        "select the new item with the key of the selected item" {
            val state = TreeState(createTree())
            val oldItem = state.item(ROOT_B)
            state.selectItem(oldItem, isAutoSelected = false)

            state.updateNodes(createTree())

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.selectedItem shouldNot beTheSameInstanceAs(oldItem)
        }

        "deselect the selected item if there is no new item with its key" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = false)

            state.updateNodes(listOf(node("root-a")))

            state.selectedItem shouldBe null
        }

        "keep whether the selected item was selected automatically if it still exists" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = true)

            state.updateNodes(createTree())

            state.selectedItem should beTheSameInstanceAs(state.item(ROOT_B))
            state.isItemAutoSelected shouldBe true
        }

        "reset whether the selected item was selected automatically if it does not exist anymore" {
            val state = TreeState(createTree())
            state.selectItem(state.item(ROOT_B), isAutoSelected = true)

            state.updateNodes(listOf(node("root-a")))

            state.selectedItem shouldBe null
            state.isItemAutoSelected shouldBe false
        }

        "remove all items if there are no new nodes" {
            val state = TreeState(createTree())

            state.updateNodes(emptyList())

            state.items should beEmpty()
            state.visibleItems should beEmpty()
        }

        "keep the expansion over several updates only for items that still exist" {
            val state = TreeState(createTree())
            state.toggleExpanded(state.item(ROOT_B))

            state.updateNodes(listOf(node("root-a")))
            state.updateNodes(createTree())

            state.item(ROOT_B).expanded shouldBe false
            state.visibleItems should haveSize(2)
        }
    }
})

private const val ROOT_A = "root-a"
private const val A1 = "root-a|a1"
private const val A1_X = "root-a|a1|x"
private const val ROOT_B = "root-b"
private const val B1 = "root-b|b1"

/**
 * Create a tree with these items:
 *
 * 0. root-a
 * 1. root-a|a1
 * 2. root-a|a1|x
 * 3. root-b
 * 4. root-b|b1
 */
private fun createTree() = listOf(node("root-a", node("a1", node("x"))), node("root-b", node("b1")))

private fun node(name: String, vararg children: TreeNode<String>) =
    TreeNode(value = name, key = name, children = children.toList())

private fun <VALUE> TreeState<VALUE>.item(key: String) = items.single { it.key == key }

private fun <VALUE> List<TreeItem<VALUE>>.keys() = map { it.key }
