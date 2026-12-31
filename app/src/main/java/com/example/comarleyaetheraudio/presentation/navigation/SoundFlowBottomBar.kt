package com.example.comarleyaetheraudio.presentation.navigation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.ui.theme.PrismIcons

private val destinations = listOf(Screen.Home to PrismIcons.Home, Screen.Library to PrismIcons.Library,
    Screen.Search to PrismIcons.Search, Screen.Profile to PrismIcons.Profile)

@Composable
fun SoundFlowBottomBar(currentRoute: String?, onNavigate: (Screen) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding()) {
        val scroll = LocalDensity.current.fontScale > 1.14f || maxWidth < 330.dp
        val rail = if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
        Row(rail.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            destinations.forEach { (screen, icon) ->
                val active = currentRoute == screen.route
                val item = if (scroll) Modifier.widthIn(min = 80.dp) else Modifier.weight(1f)
                Column(item.heightIn(min = 56.dp)
                    .selectable(selected = active, role = Role.Tab) { onNavigate(screen) }
                    .padding(horizontal = 5.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val fill = androidx.compose.animation.animateColorAsState(
                        if (active) colors.primaryContainer else Color.Transparent,
                        androidx.compose.animation.core.tween(if (com.example.comarleyaetheraudio.ui.theme.LocalAppearance.current.motionEnabled) 160 else 0),
                        label = "navigation").value
                    Box(Modifier.background(fill,
                        RoundedCornerShape(20.dp)).padding(horizontal = 15.dp, vertical = 4.dp)) {
                        Icon(icon, null, tint = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant)
                    }
                    Text(screen.title, style = MaterialTheme.typography.labelMedium, softWrap = false,
                        color = if (active) colors.onSurface else colors.onSurfaceVariant)
                }
            }
        }
    }
}
