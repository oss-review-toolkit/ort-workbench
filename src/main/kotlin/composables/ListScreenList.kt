package org.ossreviewtoolkit.workbench.composables

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun <ITEM> ListScreenList(
    items: List<ITEM>,
    itemsEmptyText: String,
    key: (item: ITEM) -> Any,
    item: @Composable LazyItemScope.(item: ITEM) -> Unit
) {
    if (items.isEmpty()) {
        Text(itemsEmptyText, modifier = Modifier.padding(15.dp))
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            val listState = rememberLazyListState()
            val keys = remember(items, key) { items.toUniqueKeys(key) }

            LazyColumn(
                contentPadding = PaddingValues(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                state = listState
            ) {
                items(items.size, key = { keys[it] }) { index ->
                    item(items[index])
                }
            }

            VerticalScrollbar(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                adapter = rememberScrollbarAdapter(scrollState = listState)
            )
        }
    }
}

/**
 * Return a key for each item in this list that is unique within the list, as required by `LazyColumn`. The key of an
 * item is the result of [key], so that per-item state stays with the item when the list changes. If several items have
 * the same key, each repetition gets a distinct key that also contains its count of preceding items with the same key.
 */
internal fun <ITEM> List<ITEM>.toUniqueKeys(key: (item: ITEM) -> Any): List<Any> {
    val occurrences = mutableMapOf<Any, Int>()

    return map { item ->
        val itemKey = key(item)
        val occurrence = occurrences.getOrDefault(itemKey, 0)
        occurrences[itemKey] = occurrence + 1

        if (occurrence == 0) itemKey else RepeatedKey(itemKey, occurrence)
    }
}

private data class RepeatedKey(val key: Any, val occurrence: Int)
