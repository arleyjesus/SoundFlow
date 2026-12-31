package com.example.comarleyaetheraudio.presentation.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.comarleyaetheraudio.ui.theme.glassPanel

/** Keep actions in reach. In a short window let the entire form scroll as one unit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SoundFlowDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit = {},
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null
) {
    Dialog(onDismissRequest, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false
    )) {
        BoxWithConstraints(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
            .padding(12.dp).widthIn(max = if (com.example.comarleyaetheraudio.presentation.components.wideWindow()) 720.dp else 440.dp).fillMaxWidth()) {
            val compact = maxHeight < 196.dp + 70.dp * LocalDensity.current.fontScale
            val scroll = Modifier.verticalScroll(rememberScrollState())
            Surface(shape = MaterialTheme.shapes.extraLarge) {
                Column(Modifier.glassPanel().then(if (compact) scroll else Modifier)
                    .padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 12.dp)) {
                    Column(if (compact) Modifier else Modifier.weight(1f, fill = false).then(scroll)) {
                        icon?.invoke()
                        Box(Modifier.semantics { heading() }.padding(bottom = 8.dp)) {
                            ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
                        }
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                    }
                    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

/** Keep nested lazy lists bounded even when the landscape keyboard leaves just one row. */
@Composable
internal fun KeyboardViewport(modifier: Modifier, minHeight: androidx.compose.ui.unit.Dp,
    content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier) {
        val floor = minHeight * LocalDensity.current.fontScale.coerceAtMost(1.5f)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .height(maxOf(maxHeight, floor)), content = content)
    }
}
