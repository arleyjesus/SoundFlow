package com.example.comarleyaetheraudio.presentation.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import com.example.comarleyaetheraudio.domain.model.Song
import java.io.File

/** The same Coil key survives row removal, re-entry and scroll direction changes. */
@Composable
fun CoverImage(
    song: Song,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
    contentDescription: String? = null,
    crossfade: Boolean = true
) {
    val context = LocalContext.current
    val key = CoverCacheManager.key(song)
    var cachedFile by remember(key) { mutableStateOf(CoverCacheManager.known(key)) }
    var resolved by remember(key) { mutableStateOf(cachedFile != null) }
    var retry by remember(key) { mutableStateOf<File?>(null) }

    LaunchedEffect(key, retry) {
        if (retry != null) {
            CoverCacheManager.failed(key, requireNotNull(retry))
            cachedFile = null
        } else if (cachedFile != null) return@LaunchedEffect
        cachedFile = CoverCacheManager.cover(context, song)
        resolved = true
    }

    val model: Any? = cachedFile ?: song.albumArtUri?.takeUnless { it == song.contentUri }
    val animate = crossfade && com.example.comarleyaetheraudio.ui.theme.LocalAppearance.current.motionEnabled

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            model != null -> AsyncImage(
                model = remember(model, animate, context) {
                    ImageRequest.Builder(context).data(model).apply {
                        if (model is File) memoryCacheKey("thumb:${model.name}")
                    }.size(256).crossfade(animate).build()
                },
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    if (model is File && retry == null) retry = model
                },
                contentScale = ContentScale.Crop
            )
            !resolved && crossfade -> Box(Modifier.fillMaxSize().shimmer())
            else -> Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
