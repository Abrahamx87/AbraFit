/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: first-run plan picker. Three big questions, then a ready-made plan.
 */

package org.librefit.abrafit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.librefit.db.repository.DatasetRepository
import org.librefit.db.repository.UserPreferencesRepository
import org.librefit.db.repository.WorkoutRepository

private data class Option<T>(val value: T, val emoji: String, val title: String, val subtitle: String)

/** Shows the plan picker over the app the first time (after LibreFit's welcome screen). */
@Composable
fun AbraFitOnboardingHost(
    preferences: UserPreferencesRepository,
    workoutRepository: WorkoutRepository,
    datasetRepository: DatasetRepository,
) {
    val needed by preferences.abraFitOnboardingNeeded.collectAsState(initial = false)
    if (!needed) return

    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var level by remember { mutableStateOf<String?>(null) }
    var days by remember { mutableStateOf<Int?>(null) }
    var lumbar by remember { mutableStateOf<Boolean?>(null) }
    var saving by remember { mutableStateOf(false) }

    val plan = if (level == "nuevo") AbraFitSeeder.Plan.BEGINNER else AbraFitSeeder.Plan.FULL_BODY_ABC

    fun finish(createPlan: Boolean) {
        if (saving) return
        saving = true
        scope.launch {
            if (createPlan) {
                runCatching {
                    AbraFitSeeder.seedPlan(plan, lumbar == true, workoutRepository, datasetRepository)
                }
            }
            if (createPlan) preferences.saveAbraFitPlanVersion(AbraFitSeeder.PLAN_VERSION)
            preferences.saveAbraFitOnboarding(level, days)
        }
    }

    BackHandler(enabled = step > 0) { step-- }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(enabled = false) {}
            .safeDrawingPadding()
    ) {
        Column(Modifier.fillMaxSize().padding(22.dp)) {
            if (step in 1..3) {
                LinearProgressIndicator(
                    progress = { step / 4f },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                )
                Spacer(Modifier.height(24.dp))
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                },
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { s ->
                when (s) {
                    0 -> Intro(onStart = { step = 1 }, onSkip = { finish(createPlan = false) })
                    1 -> Question(
                        title = "¿Cuánto tiempo llevas en el gym?",
                        hint = "Así elegimos un plan a tu medida.",
                        options = listOf(
                            Option("nuevo", "🌱", "Soy nuevo", "Menos de 3 meses, o nunca he ido"),
                            Option("intermedio", "🔥", "Ya entreno", "De 3 meses a 1 año"),
                            Option("avanzado", "🏆", "Avanzado", "Más de 1 año entrenando"),
                        ),
                        selected = level,
                        onSelect = { level = it; step = 2 }
                    )
                    2 -> Question(
                        title = "¿Cuántos días a la semana puedes ir?",
                        hint = "Si un día faltas no pasa nada: la app siempre te dice qué toca.",
                        options = listOf(
                            Option(2, "2️⃣", "2 días", "Ideal si tienes poco tiempo"),
                            Option(3, "3️⃣", "3 días", "Lo más recomendado para empezar"),
                            Option(4, "4️⃣", "4 días", "Si tienes tiempo y ganas"),
                        ),
                        selected = days,
                        onSelect = { days = it; step = 3 }
                    )
                    3 -> Question(
                        title = "¿Te molesta la espalda baja?",
                        hint = "Si dices que sí, cambiamos ejercicios que la cargan por otros más seguros.",
                        options = listOf(
                            Option(true, "🩹", "Sí, a veces", "Prefiero ejercicios que la cuiden"),
                            Option(false, "💪", "No", "Sin molestias"),
                        ),
                        selected = lumbar,
                        onSelect = { lumbar = it; step = 4 }
                    )
                    else -> PlanReady(
                        plan = plan,
                        lumbar = lumbar == true,
                        days = days ?: 3,
                        saving = saving,
                        onConfirm = { finish(createPlan = true) }
                    )
                }
            }
        }
    }
}

@Composable
private fun Intro(onStart: () -> Unit, onSkip: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("💪", fontSize = 72.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Bienvenido a AbraFit",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Contesta 3 preguntas y te armamos tu rutina, con cada ejercicio explicado paso a paso.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(36.dp))
        BigButton("Armar mi plan", onStart)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSkip) {
            Text("Ya sé lo que hago, empezar sin plan", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun <T> Question(
    title: String,
    hint: String,
    options: List<Option<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        options.forEach { option ->
            val isSelected = option.value == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        RoundedCornerShape(20.dp)
                    )
                    .border(
                        BorderStroke(2.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { onSelect(option.value) }
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(option.emoji, fontSize = 34.sp)
                Spacer(Modifier.size(16.dp))
                Column {
                    Text(option.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(option.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PlanReady(
    plan: AbraFitSeeder.Plan,
    lumbar: Boolean,
    days: Int,
    saving: Boolean,
    onConfirm: () -> Unit,
) {
    val routines = remember(plan, lumbar) { AbraFitSeeder.preview(plan, lumbar) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("🎯 Tu plan está listo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            when (plan) {
                AbraFitSeeder.Plan.BEGINNER -> "Full Body para principiantes · $days días por semana"
                AbraFitSeeder.Plan.FULL_BODY_ABC -> "Full Body A-B-C · $days días por semana"
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(18.dp))

        routines.forEach { (title, count) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🏋️", fontSize = 26.sp)
                Spacer(Modifier.size(14.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$count ejercicios", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("¿Por qué este plan?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
                when (plan) {
                    AbraFitSeeder.Plan.BEGINNER ->
                        "Al empezar, entrenar todo el cuerpo 2–3 veces por semana es lo que más resultados da. " +
                            "Usamos sobre todo máquinas porque guían el movimiento y aprendes la técnica sin riesgo. " +
                            "Dejas 2–3 repeticiones en reserva: suficiente para avanzar sin lastimarte."
                    AbraFitSeeder.Plan.FULL_BODY_ABC ->
                        "Cada músculo se trabaja 2 veces por semana o más, que es lo que mejor funciona para crecer. " +
                            "Las superseries juntan ejercicios que no compiten entre sí para ahorrar tiempo sin perder rendimiento."
                },
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Rotas las rutinas en orden cada vez que vas: si faltas, la app te dice cuál sigue.",
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(24.dp))
        if (saving) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            BigButton("¡Vamos! 💪", onConfirm)
        }
    }
}

@Composable
private fun BigButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(58.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
