package com.example.comarleyaetheraudio.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.ui.theme.windowSizeDp

@Composable
internal fun wideWindow(): Boolean {
    val size = windowSizeDp()
    return size.width >= 560.dp && size.width > size.height
}

/** Move the same sections when resizing. Keep pickers, effects and pending edits alive. */
@Composable
internal fun AdaptiveSections(
    modifier: Modifier,
    padding: PaddingValues,
    gap: Dp,
    split: Boolean = wideWindow() && windowSizeDp().width >= 600.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.45f),
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit
) {
    val stack = rememberScrollState()
    val left = rememberScrollState()
    val right = rememberScrollState()
    val start = remember { movableContentOf { block: @Composable ColumnScope.() -> Unit ->
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap), content = block)
    } }
    val end = remember { movableContentOf { block: @Composable ColumnScope.() -> Unit ->
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap), content = block)
    } }
    if (split) {
        Row(modifier) {
            Box(Modifier.weight(1f).verticalScroll(left).padding(padding)) { start(first) }
            Box(Modifier.weight(1f).verticalScroll(right).padding(padding)) { end(second) }
        }
    } else {
        Column(modifier.verticalScroll(stack).padding(padding), verticalArrangement = Arrangement.spacedBy(gap)) {
            start(first)
            end(second)
        }
    }
}

/** Keep a single lazy state and stable keys across changes in column count. */
@Composable
internal fun LibraryGrid(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: LazyGridScope.() -> Unit
) {
    val cells = if (wideWindow()) GridCells.Adaptive(280.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f))
        else GridCells.Fixed(1)
    LazyVerticalGrid(cells, modifier, contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = verticalArrangement, content = content)
}

internal fun LazyGridScope.section(key: Any? = null, content: @Composable LazyGridItemScope.() -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}
