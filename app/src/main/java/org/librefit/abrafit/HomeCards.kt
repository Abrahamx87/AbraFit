/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val OnAccent = Color(0xFF190A04)

/** The one thing to do on Home: start today's session, or go on with the one that was left. */
@Composable
fun TodayCard(
    routineTitle: String,
    daysSinceLastWorkout: Long?,
    minutesDone: Int?,
    onStart: () -> Unit,
    onDiscard: () -> Unit,
) {
    val running = minutesDone != null
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(30.dp))
            .padding(22.dp)
    ) {
        Text(if (running) "Lo dejaste a medias" else "Hoy toca", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(routineTitle.substringBefore(" · ").ifBlank { "Entrenamiento" }, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Bold)
        Text(
            if (running) "Llevas $minutesDone min. Sigues justo donde te quedaste." else advice(daysSinceLastWorkout),
            Modifier.padding(top = 6.dp), fontSize = 16.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onStart,
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = OnAccent),
            modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp)
        ) { Text(if (running) "Continuar" else "Empezar", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        if (running) TextButton(onDiscard, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) {
            Text("Descartar", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun advice(days: Long?): String = when {
    days == null -> "Tu primera sesión. Vamos paso a paso."
    days == 0L -> "Ya entrenaste hoy. Descansa y vuelve mañana o pasado."
    days == 1L -> "Entrenaste ayer. Si te sientes cansado, espera un día."
    days <= 3 -> "Último entrenamiento: hace $days días. Vas bien."
    days <= 6 -> "Hace $days días. No repongas nada: solo haz esta sesión."
    days <= 13 -> "Hace $days días. Hoy deja 2 o 3 repeticiones guardadas."
    else -> "Hace $days días. Vuelve suave: te bajo el peso y subimos poco a poco."
}

/** Offers the new version of the A-B-C routines; nothing changes until it is accepted. */
@Composable
fun PlanUpdateCard(onAccept: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(24.dp))
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Tu rutina tiene mejoras", Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        TextButton(onClick = { open = true }) { Text("Ver", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Mejoras a tus días A, B y C") },
        text = { PlanChanges() },
        confirmButton = { TextButton(onClick = { open = false; onAccept() }) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Ahora no") } }
    )
}

@Composable
private fun PlanChanges() = Column {
    listOf(
        "Pecho tres días en vez de dos.",
        "Laterales los tres días.",
        "Las superseries juntan músculos opuestos, como press con remo.",
        "Cada día empieza un músculo distinto.",
        "El abdomen va al final para que proteja tu espalda cuando cargas.",
    ).forEach { Text(it, Modifier.padding(vertical = 5.dp), fontSize = 16.sp, lineHeight = 22.sp) }
    Text(
        "Cambia los ejercicios de esos tres días. Tu historial y tus pesos se conservan.",
        Modifier.padding(top = 10.dp), fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
