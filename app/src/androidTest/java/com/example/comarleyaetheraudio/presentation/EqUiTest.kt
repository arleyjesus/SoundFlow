package com.example.comarleyaetheraudio.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.player.*
import com.example.comarleyaetheraudio.presentation.settings.DspConsole
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class EqUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun oneEngineTwoPanelsAndPersistentOptInProfile() {
        val prefs = InstrumentationRegistry.getInstrumentation().targetContext.getSharedPreferences("sf_eq_v1",0)
        val name = "Test" + System.nanoTime()
        val dsp = MusicDsp(true)
        fun click(label: String) {
            val node = compose.onNodeWithText(label)
            if (label in listOf("Gráfico", "Paramétrico", "Perfiles", "A", "B", "Sin efectos")) node.performScrollTo()
            node.performClick()
        }
        try {
            compose.setContent {
                var req by remember { mutableStateOf(dsp.request) }
                MaterialTheme {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        DspConsole(dsp, req, "Prueba", false, true, 0, {}) {
                            check(dsp.update(it))
                            req = dsp.request
                        }
                    }
                }
            }
            click("Gráfico")
            click("Perfiles")
            click("Graves")
            click("Paramétrico")
            compose.runOnIdle {
                assertTrue(dsp.request.advanced)
                assertEquals(EqProfile.stock["Graves"],dsp.request.profile)
            }
            click("B")
            compose.runOnIdle { assertEquals(EqProfile.flat,dsp.request.profile) }
            click("A")
            click("Perfiles")
            click("Guardar actual")
            compose.onNode(hasSetTextAction()).performTextInput(name)
            click("Guardar")
            compose.runOnIdle { assertEquals(EqProfile.stock["Graves"], EqProfile.parse(prefs.getString(name,null))) }
            click("Sin efectos")
            compose.runOnIdle { assertFalse(dsp.request.active) }
        } finally {
            prefs.edit().remove(name).apply()
            dsp.close()
        }
    }
}
