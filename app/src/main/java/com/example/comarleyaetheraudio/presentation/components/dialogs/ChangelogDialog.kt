package com.example.comarleyaetheraudio.presentation.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import com.example.comarleyaetheraudio.BuildConfig
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ChangelogDialog(onDismiss: () -> Unit) {
    SoundFlowDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "SoundFlow ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Novedades de esta actualización",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(Modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChangelogItem("1", "Audio Lab incorpora ecualización gráfica y paramétrica para música. Empieza sin efectos.")
                ChangelogItem("2", "Compara dos ajustes y guarda tus perfiles. Puedes volver al original con Bypass.")
                ChangelogItem("3", "Consulta la respuesta combinada y los picos de señal. La compensación de ganancia es opcional.")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Continuar")
            }
        }
    )
}

@Composable
private fun ChangelogItem(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(number, modifier = Modifier.padding(end = 8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
