package com.example.comarleyaetheraudio.presentation.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.comarleyaetheraudio.domain.model.LyricLine
import com.example.comarleyaetheraudio.ui.theme.LocalAppearance

@Composable
fun LyricsView(
    lyrics: List<LyricLine>,
    currentPositionMs: Long,
    modifier: Modifier = Modifier,
    font: Int = 20,
    onSeek: (Long) -> Unit = {}
) {
    if (lyrics.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No hay letras disponibles (.lrc)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    // Encontrar la línea actual según el tiempo de reproducción
    val activeIndex = remember(currentPositionMs, lyrics) {
        if (lyrics.first().timeMs < 0) -1 else lyrics.indexOfLast { it.timeMs <= currentPositionMs }
    }

    val listState = rememberLazyListState()
    val animationsEnabled = LocalAppearance.current.motionEnabled

    // Scroll automático al avanzar la letra
    LaunchedEffect(activeIndex, animationsEnabled, lyrics) {
        if (activeIndex >= 0 && activeIndex < lyrics.size) {
            if (animationsEnabled) listState.animateScrollToItem(activeIndex)
            else listState.scrollToItem(activeIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        itemsIndexed(lyrics) { index, line ->
            val isActive = index == activeIndex
            Text(
                text = line.text,
                fontSize = if (isActive) (font + 3).sp else font.sp,
                lineHeight = (font + 10).sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (line.timeMs < 0) Modifier else Modifier.clickable(onClickLabel = "Ir a la línea") { onSeek(line.timeMs) })
                    .heightIn(min = 48.dp).padding(vertical = 10.dp, horizontal = 16.dp)
            )
        }
    }
}
