package com.lchristmann.dacapo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.ui.theme.LocalWorld
import sh.calvin.reorderable.ReorderableColumn

fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }

/**
 * A short list with handles for dragging. Screen readers get "move up" and "move down" on the handle instead.
 */
@Composable
fun <T> ReorderableNames(
    items: List<T>,
    id: (T) -> Long,
    onOrder: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(T) -> Unit
) {
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    ReorderableColumn(
        list = items,
        onSettle = { from, to -> onOrder(items.moved(from, to).map(id)) },
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { index, item, _ ->
        key(id(item)) {
            ReorderableItem {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    content(item)
                    val move = { to: Int ->
                        onOrder(items.moved(index, to).map(id))
                        true
                    }
                    Icon(
                        Icons.DragHandle,
                        stringResource(R.string.drag),
                        Modifier
                            .draggableHandle()
                            .semantics {
                                customActions = buildList {
                                    if (index > 0) add(CustomAccessibilityAction(up) { move(index - 1) })
                                    if (index <
                                        items.lastIndex
                                    ) {
                                        add(CustomAccessibilityAction(down) { move(index + 1) })
                                    }
                                }
                            }
                            .padding(12.dp),
                        tint = LocalWorld.current.muted
                    )
                }
            }
        }
    }
}
