package com.example.comarleyaetheraudio.presentation.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.ui.theme.*

/** One bounded cover request shared by four passive views. No player or playback observers. */
@Composable
internal fun StylePicker(song: Song?, selected: PrismaStyle, choose: (PrismaStyle) -> Unit) {
    val context = LocalContext.current
    val art by produceState<Any?>(null, song?.id, song?.path, song?.albumArtUri) {
        value = song?.let { CoverCacheManager.getOrFetchCover(context, it.id, it.albumArtUri, it.path) ?: it.albumArtUri }
    }
    val image = rememberAsyncImagePainter(remember(art, context) {
        ImageRequest.Builder(context).data(art).size(400).build()
    })
    val c = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val columns = if (maxWidth >= 610.dp && LocalDensity.current.fontScale <= 1.35f) 4
            else if (maxWidth < 274.dp || (LocalDensity.current.fontScale > 1.5f && maxWidth < 420.dp)) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrismaStyle.entries.chunked(columns).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { style ->
                        val active = style == selected
                        val edge by animateColorAsState(if (active) c.primary else c.outlineVariant,
                            tween(if (LocalAppearance.current.motionEnabled) 160 else 0), label = "estilo")
                        val shape = MaterialTheme.shapes.large
                        Column(Modifier.weight(1f).clip(shape)
                            .background(if (active) c.primaryContainer else c.surfaceContainer)
                            .border(if (active) 2.dp else 1.dp, edge, shape)
                            .selectable(active, role = Role.RadioButton) { choose(style) }
                            .semantics { stateDescription = style.detail }.padding(6.dp)) {
                            PlayerSample(style, song) { modifier ->
                                if (art != null) Image(image, null, modifier, contentScale = ContentScale.Crop)
                                else Box(modifier.background(c.primaryContainer), contentAlignment = Alignment.Center) {
                                    Icon(PrismIcons.Album, null, Modifier.fillMaxSize(.65f), tint = c.onPrimaryContainer)
                                }
                            }
                            Row(Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(style.label, Modifier.weight(1f), fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) c.onPrimaryContainer else c.onSurface)
                                if (active) Icon(Icons.Default.Check, null,
                                    Modifier.size(22.dp).background(c.primary, CircleShape).padding(3.dp), tint = c.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSample(style: PrismaStyle, song: Song?, artwork: @Composable (Modifier) -> Unit) {
    val a = LocalAppearance.current
    val c = MaterialTheme.colorScheme
    val flow = style == PrismaStyle.FLOW
    val hifi = style == PrismaStyle.HIFI
    val studio = style == PrismaStyle.STUDIO
    val light = if (a.glass) Modifier.prismaLight(a.isDarkMode, c.primary, style) else Modifier
    // All four samples have the same frame. Typography inside it scales with the artwork.
    Box(Modifier.fillMaxWidth().clearAndSetSemantics { }.clip(MaterialTheme.shapes.medium)
        .background(c.background).then(light), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = 164.dp).fillMaxWidth().aspectRatio(.76f).padding(8.dp)) {
            val side = maxWidth
            val density = LocalDensity.current
            val titleSize = with(density) { (side * .083f).toSp() }
            val secondarySize = with(density) { (side * .061f).toSp() }
            val caption: @Composable () -> Unit = {
                Column(horizontalAlignment = if (flow || studio) Alignment.Start else Alignment.CenterHorizontally) {
                    Text(song?.title ?: "SoundFlow", maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontFamily = if (hifi) FontFamily.Serif else FontFamily.SansSerif,
                        fontSize = titleSize, lineHeight = titleSize * 1.25f, color = c.onBackground,
                        fontWeight = if (hifi) FontWeight.Normal else FontWeight.Bold)
                    Text(song?.artist ?: "Cadencia", fontSize = secondarySize, lineHeight = secondarySize * 1.25f,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, color = c.onSurfaceVariant)
                }
            }
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly) {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = if (flow) Alignment.Start else Alignment.CenterHorizontally) {
                    when {
                        studio -> Column(Modifier.fillMaxWidth().glassPanel(MaterialTheme.shapes.small).padding(7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                artwork(Modifier.size(side * .33f).clip(RoundedCornerShape(5.dp)))
                                Spacer(Modifier.width(6.dp))
                                caption()
                            }
                            HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(PrismIcons.Info, null, Modifier.size(side * .12f), tint = c.primary)
                                Text("  Inspector", fontSize = secondarySize, lineHeight = titleSize, color = c.onSurface)
                                Spacer(Modifier.weight(1f))
                                Icon(PrismIcons.Mix, null, Modifier.size(side * .1f), tint = c.onSurface)
                            }
                        }
                        hifi -> Box(Modifier.size(side * .78f).background(Color(0xff181923), CircleShape),
                            contentAlignment = Alignment.Center) {
                            artwork(Modifier.fillMaxSize(.8f).clip(CircleShape))
                            Box(Modifier.size(side * .085f).background(c.background, CircleShape))
                        }
                        else -> artwork(Modifier.size(side * if (flow) .86f else .69f)
                            .clip(RoundedCornerShape(if (flow) 10.dp else 5.dp)))
                    }
                    if (!studio) caption()
                }
                Row(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(c.outlineVariant)) {
                    Spacer(Modifier.fillMaxHeight().fillMaxWidth(.34f).background(c.primary))
                }
                Row(Modifier.fillMaxWidth().height(side * .26f), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    listOf(PrismIcons.Shuffle, PrismIcons.Prev, PrismIcons.Play, PrismIcons.Next, PrismIcons.Repeat)
                        .forEachIndexed { i, icon ->
                            val play = i == 2
                            Icon(icon, null, if (play) Modifier.size(side * .2f).background(c.primary, CircleShape)
                                .padding(side * .04f) else Modifier.size(side * .10f),
                                tint = if (play) c.onPrimary else c.onBackground)
                        }
                }
            }
        }
    }
}
