/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit.guided

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.librefit.R
import org.librefit.abrafit.Reason
import org.librefit.abrafit.SpanishGuides
import org.librefit.abrafit.Why
import org.librefit.enums.SetMode
import org.librefit.enums.exercise.Equipment
import org.librefit.ui.components.AnimatedExerciseImage
import org.librefit.ui.models.UiExerciseWithSets

/** What the screen can do. Grouped so previews and tests can pass nothing. */
class GuidedActions(
    val setLength: (SessionLength) -> Unit = {},
    val start: () -> Unit = {},
    val nextWarmUpStep: () -> Unit = {},
    val skipWarmUp: () -> Unit = {},
    val setWeight: (Double) -> Unit = {},
    val finishSet: () -> Unit = {},
    val answerAmount: (Int) -> Unit = {},
    val answerReserve: (Int) -> Unit = {},
    val finishApproach: () -> Unit = {},
    val startNow: () -> Unit = {},
    val moreRest: () -> Unit = {},
    val undo: () -> Unit = {},
    val postpone: () -> Unit = {},
    val unpair: () -> Unit = {},
    val skip: () -> Unit = {},
    val replace: (UiExerciseWithSets) -> Unit = {},
    val alternatives: suspend (String) -> List<UiExerciseWithSets> = { emptyList() },
    val showList: () -> Unit = {},
    val finish: () -> Unit = {},
    val pause: () -> Unit = {},
    val leave: () -> Unit = {},
    val setImages: (Boolean) -> Unit = {},
)

/** Whether exercise pictures are drawn. The switch is in Settings and in the options of an exercise. */
private val LocalShowImages = staticCompositionLocalOf { false }

private enum class Sheet { HOW, WHY, OPTIONS }

/** Near-black on the accent: white on this orange is hard to read in a bright gym. */
private val OnAccent = Color(0xFF190A04)

@Composable
fun GuidedWorkoutContent(
    title: String,
    state: GuidedState,
    exercises: List<UiExerciseWithSets>,
    restTime: Int,
    actions: GuidedActions,
    showImages: Boolean = false,
) = CompositionLocalProvider(LocalShowImages provides showImages) {
    val current = exercises.firstOrNull { it.exercise.id == state.current?.exerciseId }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var askPause by remember { mutableStateOf(false) }
    val close = { if (state.phase == Phase.PREVIEW || state.phase == Phase.LOADING) actions.leave() else askPause = true }

    BackHandler(onBack = close)

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = close) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Salir")
                }
                Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    if (state.phase != Phase.PREVIEW && state.phase != Phase.LOADING) SessionProgress(exercises)
                }
                if (current != null && state.phase in listOf(Phase.WARM_UP, Phase.SET, Phase.REST)) {
                    IconButton(onClick = { sheet = Sheet.OPTIONS }) {
                        Icon(painterResource(R.drawable.ic_more_options), contentDescription = "Opciones del ejercicio")
                    }
                } else Spacer(Modifier.size(48.dp))
            }

            AnimatedContent(
                targetState = state.phase to state.current?.setId.takeIf { state.phase == Phase.SET },
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                modifier = Modifier.weight(1f),
                label = "guided_phase"
            ) { (phase, _) ->
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    when (phase) {
                        Phase.LOADING -> Unit
                        Phase.PREVIEW -> Preview(title, state, exercises, actions)
                        Phase.WARM_UP -> WarmUp(state, current, exercises, restTime, actions)
                        Phase.SET -> if (current != null) WorkingSet(state, current, exercises, actions) { sheet = it }
                        Phase.REST -> Rest(state, current, exercises, restTime, actions)
                        Phase.DONE -> Done(exercises, actions)
                    }
                }
            }
        }
    }

    if (askPause) {
        AlertDialog(
            onDismissRequest = { askPause = false },
            title = { Text("¿Salir del entrenamiento?") },
            text = { Text("Tu avance queda guardado. Lo continúas desde Inicio, justo donde vas.") },
            confirmButton = { TextButton(onClick = { askPause = false; actions.pause() }) { Text("Salir") } },
            dismissButton = { TextButton(onClick = { askPause = false }) { Text("Seguir entrenando") } }
        )
    }

    if (current != null) when (sheet) {
        Sheet.HOW -> HowSheet(current) { sheet = null }
        Sheet.WHY -> WhySheet(current.exerciseDC.name, Why.of(title, current, state.current?.superset == true)) { sheet = null }
        Sheet.OPTIONS -> OptionsSheet(current, state.current?.superset == true, actions) { sheet = null }
        null -> Unit
    }
}

// ---------------------------------------------------------------------------------------------
// Pieces
// ---------------------------------------------------------------------------------------------

/** One mark per set, with a gap between exercises, so what is left can be seen at a glance. */
@Composable
private fun SessionProgress(exercises: List<UiExerciseWithSets>) {
    val order = GuidedPlanner.sequence(exercises)
    val done = exercises.flatMap { it.sets }.filter { it.completed }.map { it.id }.toSet()
    val filled = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${done.size} de ${order.size} series hechas" }
    ) {
        order.forEachIndexed { i, ref ->
            if (i > 0) Spacer(Modifier.width(if (order[i - 1].block != ref.block) 7.dp else 2.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .background(if (ref.setId in done) filled else empty, CircleShape)
            )
        }
    }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Button(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.Confirm); onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = OnAccent),
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp)
    ) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium, fontSize = 16.sp)
    }
}

@Composable
private fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)

@Composable
private fun Supporting(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(text, modifier, fontSize = 16.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align)

@Composable
private fun ExercisePicture(images: List<String>, name: String, modifier: Modifier) = if (!LocalShowImages.current) Unit else AnimatedExerciseImage(
    images = images,
    contentDescription = name,
    contentScale = ContentScale.Crop,
    modifier = modifier.clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
)

@Composable
private fun Countdown(seconds: Int, total: Int, size: Int = 208) {
    val share by animateFloatAsState(
        if (total > 0) (seconds.toFloat() / total).coerceIn(0f, 1f) else 0f, tween(300, easing = LinearEasing), label = "countdown"
    )
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val accent = MaterialTheme.colorScheme.primary
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            drawArc(track, 0f, 360f, false, style = Stroke(12.dp.toPx()))
            drawArc(accent, -90f, 360f * share, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(
            "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}",
            fontSize = (size * 0.27f).sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Before
// ---------------------------------------------------------------------------------------------

@Composable
private fun ColumnScope.Preview(title: String, state: GuidedState, exercises: List<UiExerciseWithSets>, actions: GuidedActions) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Heading(title.substringBefore(" · ").ifBlank { "Tu rutina" })
        Supporting(
            "${exercises.size} ejercicios, ${exercises.sumOf { it.sets.size }} series, unos ${GuidedPlanner.estimateMinutes(exercises)} minutos",
            Modifier.padding(top = 4.dp)
        )

        Text("¿Cuánto tiempo tienes?", Modifier.padding(top = 26.dp, bottom = 10.dp), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionLength.entries.forEach { length ->
                val selected = state.length == length
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .selectable(selected, role = Role.RadioButton) { actions.setLength(length) }
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .heightIn(min = 66.dp)
                ) {
                    val color = if (selected) OnAccent else MaterialTheme.colorScheme.onSurface
                    Text(length.title, color = color, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(length.detail, color = color.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
        }

        Text("Lo que harás", Modifier.padding(top = 26.dp, bottom = 4.dp), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        GuidedPlanner.blocks(exercises).forEachIndexed { i, block ->
            Row(Modifier.padding(vertical = 9.dp)) {
                Text("${i + 1}", Modifier.width(28.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Column {
                    block.forEach { Text(it.exerciseDC.name, fontSize = 16.sp, lineHeight = 23.sp) }
                    if (block.size > 1) Supporting("En superserie")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    MainButton("Empezar", actions.start)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ColumnScope.WarmUp(
    state: GuidedState, current: UiExerciseWithSets?, exercises: List<UiExerciseWithSets>, restTime: Int, actions: GuidedActions
) {
    var why by remember { mutableStateOf<Reason?>(null) }
    val approaches = current?.let { GuidedPlanner.approaches(exercises, it.exercise.id) }.orEmpty()
    val step = state.warmUpStep
    val approach = approaches.getOrNull(step - GuidedSession.GENERAL_STEPS)
    val total = if (state.length == SessionLength.QUICK) 180 else 300

    Column(
        Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            step == 0 -> {
                Countdown(restTime, total)
                Heading("Entra en calor", Modifier.padding(top = 30.dp))
                Supporting("Bici o caminadora a paso suave. Debes poder platicar sin que te falte el aire.", Modifier.padding(top = 8.dp), TextAlign.Center)
            }

            step == 1 -> {
                ExercisePicture(listOf("Bird_Dog/0.webp", "Bird_Dog/1.webp"), "Bird dog", Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 340.dp))
                Heading("Bird dog", Modifier.padding(top = 24.dp))
                Supporting("Estira un brazo y la pierna contraria. 6 por lado, 8 segundos cada una, sin mover la cadera.", Modifier.padding(top = 8.dp), TextAlign.Center)
            }

            current != null && approach != null -> {
                ExercisePicture(current.exerciseDC.images, current.exerciseDC.name, Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 300.dp))
                Supporting("Aproximación ${step - GuidedSession.GENERAL_STEPS + 1} de ${approaches.size}", Modifier.padding(top = 20.dp))
                Text(approachText(state, approach), fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Supporting("${current.exerciseDC.name}. Fácil y controlado: es para calentar, no para cansarte.", Modifier.padding(top = 8.dp), TextAlign.Center)
            }
        }
    }
    MainButton(if (approach != null) "Hecha" else "Listo, siguiente", actions.nextWarmUpStep)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        QuietButton("Ya calenté", onClick = actions.skipWarmUp)
        QuietButton("Por qué") { why = when { step == 0 -> Why.generalWarmUp; step == 1 -> Why.birdDog; else -> Why.approach } }
    }
    why?.let { WhySheet("Calentamiento", listOf(it)) { why = null } }
}

private fun approachText(state: GuidedState, approach: Approach): String =
    if (state.kg > 0) "${state.coach.approachText(state.kg, approach.percent)} × ${approach.reps}"
    else if (approach.percent <= 50) "Muy ligero × ${approach.reps}" else "Medio × ${approach.reps}"

// ---------------------------------------------------------------------------------------------
// The set
// ---------------------------------------------------------------------------------------------

@Composable
private fun ColumnScope.WorkingSet(
    state: GuidedState, current: UiExerciseWithSets, exercises: List<UiExerciseWithSets>, actions: GuidedActions, open: (Sheet) -> Unit
) {
    val ref = state.current ?: return
    val picture = LocalShowImages.current
    if (picture) ExercisePicture(current.exerciseDC.images, current.exerciseDC.name, Modifier.weight(1f).fillMaxWidth())
    else Spacer(Modifier.weight(1f))

    Supporting("Serie ${ref.setNumber} de ${ref.setCount}", Modifier.padding(top = 16.dp))
    if (picture) Heading(current.exerciseDC.name)
    else Text(current.exerciseDC.name, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold)
    Text(goal(current), Modifier.padding(top = 6.dp), fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)

    if (current.exercise.setMode == SetMode.LOAD || current.exercise.setMode == SetMode.BODYWEIGHT_WITH_LOAD) {
        Spacer(Modifier.height(if (picture) 14.dp else 32.dp))
        WeightPicker(state, loadNote(current), actions.setWeight)
        state.target?.let { Supporting(it.message, Modifier.padding(top = 10.dp)) }
    } else tipOf(current)?.let { Supporting(it, Modifier.padding(top = 10.dp)) }

    if (!picture) Spacer(Modifier.weight(1f))
    Spacer(Modifier.height(16.dp))
    MainButton("Terminé la serie", actions.finishSet)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        QuietButton("Cómo se hace") { open(Sheet.HOW) }
        QuietButton("Por qué") { open(Sheet.WHY) }
    }
}

/** Which weight is written down, so the numbers mean the same every time. */
private fun loadNote(exercise: UiExerciseWithSets): String? = when (exercise.exerciseDC.equipment) {
    Equipment.DUMBBELL -> if (exercise.exerciseDC.id == "Goblet_Squat") null else "cada mancuerna"
    Equipment.BARBELL -> "contando la barra"
    else -> null
}

private fun tipOf(exercise: UiExerciseWithSets) = exercise.exercise.notes.substringAfter('\n', "").ifBlank { null }

private fun goal(exercise: UiExerciseWithSets): String {
    GuidedPlanner.secondsRange(exercise)?.let { return "Aguanta de ${it.first} a ${it.last} segundos" }
    val range = GuidedPlanner.repRange(exercise) ?: return "Haz tus repeticiones"
    return "${range.first} a ${range.last} repeticiones" + if (GuidedPlanner.perSide(exercise)) " por lado" else ""
}

@Composable
private fun WeightPicker(state: GuidedState, note: String?, onChange: (Double) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val coach = state.coach
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(22.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton("−", "Quitar ${coach.stepText}") { onChange(state.kg - coach.stepKg) }
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = "Escribir el peso") { editing = true }.padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (state.kg > 0) coach.text(state.kg) else "Pon tu peso",
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                fontSize = if (state.kg > 0) 30.sp else 22.sp, lineHeight = 34.sp
            )
            if (note != null) Text(note, fontSize = 14.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StepButton("+", "Agregar ${coach.stepText}") { onChange(state.kg + coach.stepKg) }
    }
    if (editing) {
        var text by remember { mutableStateOf(if (state.kg > 0) coach.text(state.kg).substringBefore(' ') else "") }
        val save = {
            text.replace(',', '.').toDoubleOrNull()?.let { onChange(coach.fromUnit(it)) }
            editing = false
        }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Peso en ${coach.unitName}") },
            text = {
                OutlinedTextField(
                    text, { new -> if (new.length <= 6 && new.all { it.isDigit() || it == '.' || it == ',' }) text = new },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() })
                )
            },
            confirmButton = { TextButton(onClick = save) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(role = Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { Text(symbol, fontSize = 30.sp, fontWeight = FontWeight.Medium) }
}

// ---------------------------------------------------------------------------------------------
// The rest
// ---------------------------------------------------------------------------------------------

@Composable
private fun ColumnScope.Rest(
    state: GuidedState, next: UiExerciseWithSets?, exercises: List<UiExerciseWithSets>, restTime: Int, actions: GuidedActions
) {
    Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(18.dp))
        when {
            state.restTotal == 0 -> Heading("Última serie")
            restTime > 0 -> {
                Countdown(restTime, state.restTotal)
                QuietButton("+10 segundos", onClick = actions.moreRest)
            }

            else -> Heading("Se acabó el descanso", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        // The ring keeps its place; only what is below it changes
        Spacer(Modifier.weight(1f))

        val last = exercises.firstOrNull { it.exercise.id == state.lastSet?.exerciseId }
        AnimatedContent(
            targetState = state.question,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(100)) },
            label = "rest_question"
        ) { question ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                when (question) {
                    Question.AMOUNT -> if (last != null) AmountQuestion(last, actions.answerAmount)
                    Question.RESERVE -> ReserveQuestion(actions.answerReserve)
                    null -> if (next != null) WhatNow(state, next, exercises, actions)
                }
            }
        }
        Spacer(Modifier.weight(1f))
    }
    if (state.question == null) MainButton("Empezar ya", actions.startNow)
    QuietButton("Deshacer la última serie", Modifier.align(Alignment.CenterHorizontally).padding(vertical = 6.dp), actions.undo)
}

@Composable
private fun AmountQuestion(exercise: UiExerciseWithSets, onAnswer: (Int) -> Unit) {
    val timed = exercise.exercise.setMode == SetMode.DURATION
    val range = GuidedPlanner.repRange(exercise)
    Heading(if (timed) "¿Cuántos segundos?" else "¿Cuántas hiciste?")
    Supporting(exercise.exerciseDC.name, Modifier.padding(top = 4.dp, bottom = 18.dp), TextAlign.Center)
    val options = when {
        timed -> listOf(15, 20, 25, 30, 35, 40, 45, 60, 75, 90)
        else -> ((range?.first ?: 8) - 3).coerceAtLeast(1).let { from -> (from until from + 10).toList() }
    }
    options.chunked(5).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { Choice("$it", highlighted = range != null && it in range, Modifier.weight(1f)) { onAnswer(it) } }
        }
    }
}

@Composable
private fun ReserveQuestion(onAnswer: (Int) -> Unit) {
    Heading("¿Cuántas más podías?")
    Supporting("Con buena técnica. Así sé si subirte el peso.", Modifier.padding(top = 4.dp, bottom = 18.dp), TextAlign.Center)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("0" to 0, "1" to 1, "2" to 2, "3 o más" to 3).forEach { (label, value) ->
            Choice(label, highlighted = false, Modifier.weight(if (value == 3) 1.5f else 1f)) { onAnswer(value) }
        }
    }
}

@Composable
private fun Choice(label: String, highlighted: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .height(60.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button) { haptic.performHapticFeedback(HapticFeedbackType.Confirm); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = if (label.length > 2) 17.sp else 23.sp, fontWeight = FontWeight.Bold,
            color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** While resting: go to the machine, load it, warm up if needed, then just breathe. */
@Composable
private fun WhatNow(state: GuidedState, next: UiExerciseWithSets, exercises: List<UiExerciseWithSets>, actions: GuidedActions) {
    val same = next.exercise.id == state.lastSet?.exerciseId
    val approaches = GuidedPlanner.approaches(exercises, next.exercise.id)
    val approach = approaches.getOrNull(state.approachesDone)

    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(26.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExercisePicture(next.exerciseDC.images, next.exerciseDC.name, Modifier.size(92.dp))
        Column(Modifier.padding(start = if (LocalShowImages.current) 16.dp else 8.dp).weight(1f)) {
            Supporting(if (same) "Quédate aquí. Sigue la serie ${state.current?.setNumber}" else "Ve a")
            Text(next.exerciseDC.name, fontSize = 21.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            if (state.kg > 0) Text("Pon ${state.coach.text(state.kg)}" + (loadNote(next)?.let { ", $it" } ?: ""), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
    }
    Spacer(Modifier.height(14.dp))
    if (approach != null) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Supporting(if (approaches.size > 1) "Aproximación ${state.approachesDone + 1} de ${approaches.size}" else "Aproximación")
                Text(approachText(state, approach), fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = actions.finishApproach,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.heightIn(min = 54.dp)
            ) { Text("Hecha", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        }
    } else Supporting(
        if (approaches.isNotEmpty()) "Ya calentaste. Respira: te aviso cuando sigas." else "Prepara el peso y respira. Te aviso cuando sigas.",
        align = TextAlign.Center
    )
}

@Composable
private fun ColumnScope.Done(exercises: List<UiExerciseWithSets>, actions: GuidedActions) {
    val sets = exercises.sumOf { e -> e.sets.count { it.completed } }
    Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
        Heading("Terminaste")
        Supporting(if (sets == 1) "1 serie hecha." else "$sets series hechas.", Modifier.padding(top = 8.dp))
    }
    MainButton("Ver mis resultados", actions.finish)
    Spacer(Modifier.height(16.dp))
}

// ---------------------------------------------------------------------------------------------
// Sheets
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuidedSheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) = ModalBottomSheet(
    onDismissRequest = onClose,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surfaceContainer
) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 28.dp), content = content)
}

@Composable
private fun HowSheet(exercise: UiExerciseWithSets, onClose: () -> Unit) = GuidedSheet(onClose) {
    HowTo(exercise)
}

@Composable
fun ColumnScope.HowTo(exercise: UiExerciseWithSets) {
    val all = exercise.exerciseDC.instructions
    val steps = all.filter { !it.startsWith(SpanishGuides.MISTAKE) && !it.startsWith(SpanishGuides.TIP) }
    val mistakes = all.filter { it.startsWith(SpanishGuides.MISTAKE) }.map { it.removePrefix(SpanishGuides.MISTAKE) }
    Heading(exercise.exerciseDC.name)
    tipOf(exercise)?.let { Text(it, Modifier.padding(top = 6.dp), fontSize = 18.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
    Spacer(Modifier.height(14.dp))
    steps.forEachIndexed { i, step ->
        Row(Modifier.padding(vertical = 7.dp)) {
            Text("${i + 1}", Modifier.width(26.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
            Text(step, fontSize = 17.sp, lineHeight = 24.sp)
        }
    }
    if (mistakes.isNotEmpty()) {
        Text("Evita", Modifier.padding(top = 14.dp, bottom = 2.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp)
        mistakes.forEach { Supporting(it, Modifier.padding(vertical = 3.dp)) }
    }
}

@Composable
private fun WhySheet(name: String, reasons: List<Reason>, onClose: () -> Unit) = GuidedSheet(onClose) { Reasons(name, reasons) }

@Composable
fun ColumnScope.Reasons(name: String, reasons: List<Reason>) {
    val uri = LocalUriHandler.current
    Heading(name)
    reasons.forEach { reason ->
        Text(reason.title, Modifier.padding(top = 18.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Supporting(reason.text, Modifier.padding(top = 3.dp))
        reason.source?.let { source ->
            Text(
                source.name,
                Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClickLabel = "Abrir el estudio") { runCatching { uri.openUri(source.url) } }.padding(vertical = 6.dp),
                fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline
            )
        }
    }
}

@Composable
private fun OptionsSheet(current: UiExerciseWithSets, superset: Boolean, actions: GuidedActions, onClose: () -> Unit) = GuidedSheet(onClose) {
    var alternatives by remember { mutableStateOf(emptyList<UiExerciseWithSets>()) }
    LaunchedEffect(current.exerciseDC.id) { alternatives = actions.alternatives(current.exerciseDC.id) }
    Options(current, superset, alternatives, actions, onClose)
}

@Composable
fun ColumnScope.Options(
    current: UiExerciseWithSets, superset: Boolean, alternatives: List<UiExerciseWithSets>, actions: GuidedActions, onClose: () -> Unit
) {
    @Composable
    fun Option(title: String, detail: String, onClick: () -> Unit) = Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { onClose(); onClick() }.padding(vertical = 11.dp)
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Supporting(detail)
    }
    Heading(current.exerciseDC.name)
    Spacer(Modifier.height(10.dp))
    Option("Máquina ocupada, luego vuelvo", "Lo dejo para el final y seguimos con lo demás.", actions.postpone)
    alternatives.forEach { Option("Cambiar por ${it.exerciseDC.name.replaceFirstChar(Char::lowercase)}", "Trabaja el mismo músculo.") { actions.replace(it) } }
    if (superset) Option("Separar la superserie", "Primero un ejercicio y luego el otro, con descanso completo.", actions.unpair)
    val images = LocalShowImages.current
    Option(if (images) "Ocultar imágenes" else "Mostrar imágenes", "En toda la app. También está en Ajustes.") { actions.setImages(!images) }
    Option("Saltar este ejercicio", "Hoy no lo haces.", actions.skip)
    Option("Ver toda la rutina", "Lista completa para editar series y notas.", actions.showList)
    Option("Terminar aquí", "Guardas lo que llevas.", actions.finish)
}
