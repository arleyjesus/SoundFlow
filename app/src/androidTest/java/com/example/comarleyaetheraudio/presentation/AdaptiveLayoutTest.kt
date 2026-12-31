package com.example.comarleyaetheraudio.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.presentation.components.AdaptiveSections
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AdaptiveLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun movingSectionsPreservesLocalEditsAndReturnsToStack() {
        var split by mutableStateOf(false)
        compose.setContent {
            AdaptiveSections(Modifier.fillMaxSize(), PaddingValues(4.dp), 8.dp, split,
                first = { Text("Perfil") },
                second = {
                    var selected by remember { mutableStateOf(false) }
                    Button({ selected = !selected }) { Text(if (selected) "Activo" else "Activar") }
                })
        }
        fun bounds(label: String) = compose.onNodeWithText(label).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Activar").performClick()
        assertTrue(bounds("Activo").top >= bounds("Perfil").bottom)
        compose.runOnIdle { split = true }
        assertTrue(bounds("Activo").left >= bounds("Perfil").right)
        compose.runOnIdle { split = false }
        assertTrue(bounds("Activo").top >= bounds("Perfil").bottom)
    }
}
