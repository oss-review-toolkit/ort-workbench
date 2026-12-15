package org.ossreviewtoolkit.workbench.composables.tree

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import org.ossreviewtoolkit.workbench.composables.Preview

@Composable
fun <VALUE> Tree(
    roots: List<TreeNode<VALUE>>,
    modifier: Modifier = Modifier,
    startExpanded: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    indentation: Dp = 5.dp,
    expandIcon: ImageVector = Icons.Default.ChevronRight,
    expandedIcon: ImageVector = Icons.Default.ExpandMore,
    iconSize: Dp = 12.dp,
    itemContent: @Composable (item: TreeItem<VALUE>, isSelected: Boolean) -> Unit = { item, isSelected ->
        DefaultItemContent(item, isSelected)
    }
) {
    Tree(
        state = remember(roots, startExpanded) { TreeState(roots, startExpanded) },
        modifier = modifier,
        listState = listState,
        indentation = indentation,
        expandIcon = expandIcon,
        expandedIcon = expandedIcon,
        iconSize = iconSize,
        itemContent = itemContent
    )
}

@Composable
fun <VALUE> Tree(
    state: TreeState<VALUE>,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    indentation: Dp = 5.dp,
    expandIcon: ImageVector = Icons.Default.ChevronRight,
    expandedIcon: ImageVector = Icons.Default.ExpandMore,
    iconSize: Dp = 12.dp,
    itemContent: @Composable (item: TreeItem<VALUE>, isSelected: Boolean) -> Unit = { item, isSelected ->
        DefaultItemContent(item, isSelected)
    }
) {
    fun handleKeyEvent(event: KeyEvent) =
        when (event.type) {
            KeyEventType.KeyUp -> {
                when (event.key) {
                    Key.DirectionDown -> {
                        state.selectNextItem()
                        true
                    }

                    Key.DirectionUp -> {
                        state.selectPreviousItem()
                        true
                    }

                    Key.DirectionLeft -> {
                        state.collapseSelectedItem()
                        true
                    }

                    Key.DirectionRight -> {
                        state.expandSelectedItem()
                        true
                    }

                    else -> false
                }
            }

            else -> false
        }

    val selectedItemIndex = state.visibleItems.indexOf(state.selectedItem)
    if (selectedItemIndex >= 0) {
        val isItemAutoSelected = state.isItemAutoSelected

        LaunchedEffect(selectedItemIndex, isItemAutoSelected) {
            // Show an item that was selected automatically, like a search hit, at the top. Only scroll to an item that
            // was selected by the user, like with the arrow keys, if it is not fully visible.
            if (isItemAutoSelected) {
                listState.animateScrollToItem(selectedItemIndex)
            } else {
                listState.scrollIntoView(selectedItemIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.onKeyEvent(::handleKeyEvent),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(state.visibleItems.size, key = { state.visibleItems[it].key }) {
            val item = state.visibleItems[it]
            Row(
                modifier = Modifier.padding(start = (indentation * item.level)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = when {
                    item.node.children.isNotEmpty() -> if (item.expanded) expandedIcon else expandIcon
                    else -> null
                }

                if (icon != null) {
                    Icon(
                        painter = rememberVectorPainter(icon),
                        contentDescription = null,
                        modifier = Modifier.size(iconSize).clickable { state.toggleExpanded(item) }
                    )
                }

                Box(
                    modifier = Modifier.padding(start = if (icon == null) iconSize else 0.dp)
                        .clickable { state.selectItem(item, isAutoSelected = false) }
                ) {
                    itemContent(item, item.index == state.selectedItem?.index)
                }
            }
        }
    }
}

/**
 * Scroll as little as possible to make the item at [index] fully visible, and do not scroll if it already is. An item
 * above the viewport is shown at the top, an item below the viewport at the bottom. If the item is larger than the
 * viewport, its top is shown.
 */
private suspend fun LazyListState.scrollIntoView(index: Int) {
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return

    val isLaidOut = visibleItems.any { it.index == index }

    if (!isLaidOut && index < visibleItems.first().index) {
        animateScrollToItem(index)
    } else {
        // Items below the viewport are not laid out, so their size is unknown. Jump to such an item to lay it out, and
        // then align it with the end of the viewport, before the next frame is drawn.
        if (!isLaidOut) scrollToItem(index)
        alignWithViewport(index, alignEnd = !isLaidOut)
    }
}

/**
 * Scroll the laid out item at [index] by the exact distance needed to make it fully visible. If [alignEnd] is true,
 * align it with the end of the viewport without an animation, even if it is already fully visible.
 */
private suspend fun LazyListState.alignWithViewport(index: Int, alignEnd: Boolean) {
    val item = layoutInfo.visibleItemsInfo.find { it.index == index } ?: return
    val viewportStart = layoutInfo.viewportStartOffset
    val viewportEnd = layoutInfo.viewportEndOffset
    val distanceToStart = item.offset - viewportStart
    val distanceToEnd = item.offset + item.size - viewportEnd

    when {
        alignEnd -> scrollBy(minOf(distanceToStart, distanceToEnd).toFloat())
        distanceToStart < 0 -> animateScrollBy(distanceToStart.toFloat())
        distanceToEnd > 0 -> animateScrollBy(minOf(distanceToStart, distanceToEnd).toFloat())
    }
}

@Composable
private fun <VALUE> DefaultItemContent(item: TreeItem<VALUE>, isSelected: Boolean) {
    Text(text = item.node.value.toString(), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
}

@Composable
@Preview
private fun TreePreview() {
    val roots = listOf(
        TreeNode(
            value = "Root",
            key = "Root",
            children = listOf(
                TreeNode(
                    value = "Child 1",
                    key = "Child 1",
                    children = listOf(
                        TreeNode(value = "Child 1.1", key = "Child 1.1"),
                        TreeNode(
                            value = "Child 1.2",
                            key = "Child 1.2",
                            children = listOf(
                                TreeNode(value = "Child 1.2.1", key = "Child 1.2.1")
                            )
                        ),
                        TreeNode(value = "Child 1.3", key = "Child 1.3")
                    )
                ),
                TreeNode(
                    value = "Child 2",
                    key = "Child 2",
                    children = listOf(
                        TreeNode(value = "Child 2.1", key = "Child 2.1"),
                        TreeNode(value = "Child 2.2", key = "Child 2.2")
                    )
                )
            )
        ),
        TreeNode(
            value = "Root 2",
            key = "Root 2",
            children = listOf(
                TreeNode(value = "Child 1", key = "Child 1"),
                TreeNode(value = "Child 2", key = "Child 2")
            )
        )
    )

    Preview {
        Tree(roots = roots, startExpanded = true)
    }
}
