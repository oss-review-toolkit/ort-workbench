package org.ossreviewtoolkit.workbench.composables.tree

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.ints.beLessThan
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalTestApi::class)
class TreeTest : WordSpec({
    "Tree" should {
        "scroll an item that was selected automatically to the top" {
            runComposeUiTest {
                val (state, listState) = setTreeContent()

                runOnIdle { state.selectItem(state.items[30], isAutoSelected = true) }
                waitForIdle()

                listState.firstVisibleItemIndex shouldBe 30
            }
        }

        "not scroll if a fully visible item is selected manually" {
            runComposeUiTest {
                val (state, listState) = setTreeContent()

                runOnIdle { state.selectItem(state.items[1], isAutoSelected = false) }
                runOnIdle { state.selectNextItem() }
                waitForIdle()

                listState.firstVisibleItemIndex shouldBe 0
                listState.firstVisibleItemScrollOffset shouldBe 0
            }
        }

        "not scroll a visible item to the top if it is selected after an automatically selected item" {
            runComposeUiTest {
                val (state, listState) = setTreeContent()
                runOnIdle { state.selectItem(state.items[20], isAutoSelected = true) }
                waitForIdle()

                runOnIdle { state.selectNextItem() }
                waitForIdle()

                listState.firstVisibleItemIndex shouldBe 20
                listState.firstVisibleItemScrollOffset shouldBe 0
            }
        }

        "scroll the next item only until it is fully visible at the bottom" {
            runComposeUiTest {
                val (state, listState) = setTreeContent()
                runOnIdle { state.selectItem(state.items[0], isAutoSelected = false) }
                waitForIdle()

                val nextIndex = listState.lastFullyVisibleIndex() + 1
                repeat(nextIndex) { runOnIdle { state.selectNextItem() } }
                waitForIdle()

                val item = listState.layoutInfo.visibleItemsInfo.single { it.index == nextIndex }
                item.offset + item.size shouldBe listState.layoutInfo.viewportEndOffset
                listState.firstVisibleItemIndex should beLessThan(nextIndex)
            }
        }

        "scroll the previous item to the top if it is above the viewport" {
            runComposeUiTest {
                val (state, listState) = setTreeContent()
                runOnIdle { state.selectItem(state.items[20], isAutoSelected = true) }
                waitForIdle()

                runOnIdle { state.selectPreviousItem() }
                waitForIdle()

                listState.firstVisibleItemIndex shouldBe 19
                listState.firstVisibleItemScrollOffset shouldBe 0
            }
        }

        "scroll the last item into view when wrapping around" {
            runComposeUiTest {
                val (state, listState) = setTreeContent()
                runOnIdle { state.selectItem(state.items[0], isAutoSelected = false) }

                runOnIdle { state.selectPreviousItem() }
                waitForIdle()

                listState.lastFullyVisibleIndex() shouldBe ITEM_COUNT - 1
            }
        }

        "scroll a hidden item below the viewport fully into view if the items have different heights" {
            runComposeUiTest {
                val (state, listState) = setVariableHeightTreeContent(mapOf(7 to 30.dp, 8 to 40.dp, 9 to 80.dp))

                runOnIdle { state.selectItem(state.items[10], isAutoSelected = false) }
                waitForIdle()

                val item = listState.layoutInfo.visibleItemsInfo.single { it.index == 10 }
                item.offset + item.size shouldBe listState.layoutInfo.viewportEndOffset
            }
        }

        "show the top of a hidden item below the viewport that is larger than the viewport" {
            runComposeUiTest {
                val (state, listState) = setVariableHeightTreeContent(mapOf(10 to 150.dp))

                runOnIdle { state.selectItem(state.items[10], isAutoSelected = false) }
                waitForIdle()

                listState.firstVisibleItemIndex shouldBe 10
                listState.firstVisibleItemScrollOffset shouldBe 0
            }
        }
    }
})

private const val ITEM_COUNT = 50

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.setTreeContent(): Pair<TreeState<String>, LazyListState> {
    val state = TreeState((0 until ITEM_COUNT).map { TreeNode(value = "Item $it", key = "item-$it") })
    val listState = LazyListState()

    setContent {
        Box(modifier = Modifier.size(width = 200.dp, height = 100.dp)) {
            Tree(state = state, listState = listState)
        }
    }

    waitForIdle()

    return state to listState
}

/** Show a tree with items of 20 dp height, except for the items with the [heights] by their index. */
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.setVariableHeightTreeContent(heights: Map<Int, Dp>): Pair<TreeState<Int>, LazyListState> {
    val state = TreeState((0 until ITEM_COUNT).map { TreeNode(value = it, key = "item-$it") })
    val listState = LazyListState()

    setContent {
        Box(modifier = Modifier.size(width = 200.dp, height = 100.dp)) {
            Tree(state = state, listState = listState) { item, _ ->
                Box(modifier = Modifier.size(width = 100.dp, height = heights[item.node.value] ?: 20.dp))
            }
        }
    }

    waitForIdle()

    return state to listState
}

private fun LazyListState.lastFullyVisibleIndex(): Int {
    val viewportEnd = layoutInfo.viewportEndOffset
    return layoutInfo.visibleItemsInfo.last { it.offset + it.size <= viewportEnd }.index
}
