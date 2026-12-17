/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: the four words a beginner needs, shown on Home until closed.
 */

package org.librefit.abrafit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BeginnerGuideCard(onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("📘  Guía rápida", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Term("🔢", "Repetición (rep)", "Hacer el movimiento una vez: subir y bajar.")
            Term("🔁", "Serie", "Varias repeticiones seguidas. \"3 × 10\" = 3 series de 10 reps.")
            Term("🎯", "RIR 2–3", "Termina la serie cuando sientas que podrías hacer 2 o 3 más. No hace falta llegar al fallo.")
            Term("⏱️", "Descanso", "Al marcar una serie, empieza el cronómetro. Espera a que suene antes de la siguiente.")
            Term("👆", "¿Cómo se hace?", "Toca cualquier ejercicio para ver la animación, los pasos y los errores comunes.")
            Term("📈", "Para avanzar", "Cuando llegues al máximo de reps en todas las series, sube un poco el peso. La app te avisa.")
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Entendido", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Term(emoji: String, title: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.size(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
