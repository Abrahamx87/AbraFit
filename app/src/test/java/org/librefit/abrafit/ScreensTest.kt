package org.librefit.abrafit

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.runner.RunWith
import org.librefit.abrafit.guided.*
import org.librefit.db.entity.ExerciseDC
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.models.Weight
import org.librefit.ui.models.*
import org.librefit.ui.models.mappers.toUi
import org.librefit.ui.screens.beforeSaving.BeforeSavingScreenContent
import org.librefit.ui.screens.home.HomeScreenContent
import org.librefit.ui.theme.LibreFitTheme
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test

/** Real screens at the size of a Galaxy S25 Ultra. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "es-w412dp-h891dp-night-xhdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val catalog = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<ExerciseDC>>(File("src/main/res/raw/exercises.json").readText())
        .map(SpanishGuides::apply).associateBy { it.id }
    private val coach = LoadCoach("kg", 2.5, 1.0)

    private fun day(routine: Int) = AbraFitSeeder.demo(routine, catalog.keys).mapIndexed { i, e ->
        UiExerciseWithSets(
            UiExercise(id = i + 1L, idExerciseDC = e.exercise.idExerciseDC, notes = e.exercise.notes, setMode = e.exercise.setMode, restTime = e.exercise.restTime),
            e.sets.mapIndexed { s, _ -> UiSet(id = (i + 1) * 10L + s) }.toImmutableList(),
            catalog.getValue(e.exercise.idExerciseDC).toUi()
        )
    }

    private fun done(list: List<UiExerciseWithSets>, count: Int): List<UiExerciseWithSets> {
        val ids = GuidedPlanner.sequence(list).take(count).map { it.setId }.toSet()
        return list.map { e -> e.copy(sets = e.sets.map { if (it.id in ids) it.copy(completed = true, reps = 7, load = Weight.kilograms(40.0)) else it }.toImmutableList()) }
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) { content() } }
        rule.mainClock.advanceTimeBy(900)
        rule.waitForIdle()
        Thread.sleep(1200) // images load on another thread
        rule.mainClock.advanceTimeBy(100)
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    private fun guided(name: String, list: List<UiExerciseWithSets>, state: GuidedState, rest: Int = 0, images: Boolean = false) = shot(name) {
        val order = GuidedPlanner.sequence(list); val done = list.sumOf { e -> e.sets.count { it.completed } }
        GuidedWorkoutContent("Día A · Full Body", state.copy(coach = coach, current = state.current ?: GuidedPlanner.next(list), lastSet = order.getOrNull(done - 1)), list, rest, GuidedActions(), images)
    }

    private val a = day(0)
    private val up get() = coach.firstSet(6..8, 1..2, listOf(PastSet(40.0, 8), PastSet(40.0, 8)), 4)

    @Test fun s01() = shot("01_inicio") {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.padding(16.dp).padding(top = 60.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TodayCard("Día B · Full Body", 2, null, {}, {}); PlanUpdateCard {}
                TodayCard("Día A · Full Body", 2, 18, {}, {})
            }
        }
    }
    @Test fun s02() = guided("02_antes", a, GuidedState(Phase.PREVIEW))
    @Test fun s03() = guided("03_calor", a, GuidedState(Phase.WARM_UP), 252)
    @Test fun s04() = guided("04_aproximacion", a, GuidedState(Phase.WARM_UP, warmUpStep = 2, kg = 80.0))
    @Test fun s05() = guided("05_serie", done(a, 2), GuidedState(Phase.SET, target = up, kg = 42.5))
    @Test fun s06() = guided("06_buscar_peso", a, GuidedState(Phase.SET, target = coach.firstSet(6..8, 1..2, emptyList(), null)))
    @Test fun s07() = guided("07_cuantas", done(a, 3), GuidedState(Phase.REST, question = Question.AMOUNT, restTotal = 120), 116)
    @Test fun s08() = guided("08_reserva", done(a, 3), GuidedState(Phase.REST, question = Question.RESERVE, restTotal = 120), 113)
    @Test fun s09() = guided("09_descanso_aproximar", done(a, 3), GuidedState(Phase.REST, restTotal = 120, kg = 50.0), 108)
    @Test fun s10() = guided("10_descanso", done(a, 5), GuidedState(Phase.REST, restTotal = 60, kg = 50.0), 41)
    @Test fun s11() = guided("11_final", done(a, 14), GuidedState(Phase.DONE))

    private fun sheet(name: String, content: @Composable ColumnScope.() -> Unit) = shot(name) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize()) { Column(Modifier.padding(22.dp), content = content) }
    }
    @Test fun s12() = sheet("12_porque") { Reasons(a[1].exerciseDC.name, Why.of("Día A · Full Body", a[1], true)) }
    @Test fun s13() = sheet("13_opciones") {
        Options(a[1], true, SpanishGuides.alternatives.getValue("Incline_Dumbbell_Press").map { UiExerciseWithSets(exerciseDC = catalog.getValue(it).toUi()) }, GuidedActions()) {}
    }
    @Test fun s14() = sheet("14_como") { HowTo(a[1]) }
    @Test fun s15() = sheet("15_resultados") {
        WorkoutSummaryCard(WorkoutSummary(14, 14, 108, 6, 5, listOf(PersonalRecord("Press inclinado con mancuernas", "42.5 kg × 8")), listOf("Sentadilla hack (máquina)"), emptyList()))
    }
    @Test @Config(sdk = [35], application = Application::class, qualifiers = "es-w360dp-h640dp-night-xhdpi", fontScale = 1.3f)
    fun s16() = guided("16_letra_grande", done(a, 2), GuidedState(Phase.SET, target = up, kg = 42.5))
    @Test @Config(sdk = [35], application = Application::class, qualifiers = "es-w360dp-h640dp-night-xhdpi", fontScale = 1.3f)
    fun s17() = guided("17_letra_grande_descanso", done(a, 3), GuidedState(Phase.REST, question = Question.AMOUNT, restTotal = 120), 116)

    @OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
    private fun full(name: String, content: @Composable androidx.compose.animation.SharedTransitionScope.(androidx.compose.animation.AnimatedVisibilityScope) -> Unit) = shot(name) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            androidx.compose.animation.SharedTransitionLayout {
                androidx.compose.animation.AnimatedVisibility(true) { this@SharedTransitionLayout.content(this) }
            }
        }
    }
    private val routines = listOf("A", "B", "C").mapIndexed { i, d -> UiWorkout(id = i + 1L, title = "Día $d · Full Body") }

    @Test fun s18() = full("18_inicio_completo") { scope ->
        HomeScreenContent({}, {}, routines, null, false, {}, scope, {}, { _, _ -> }, {}, nextRoutine = routines[1], daysSinceLastWorkout = 0, planUpdateAvailable = true)
    }
    @Test fun s19() = full("19_resultados_completo") { scope ->
        BeforeSavingScreenContent({}, {}, {}, {}, {}, done(a, 14), routines[0], routines[0], Weight.kilograms(4960.0), false, false, scope, false, false, {}, {}, {}, {}, {}, {},
            WorkoutSummary(14, 14, 108, 6, 5, listOf(PersonalRecord("Press inclinado con mancuernas", "22.5 kg × 8")), listOf("Sentadilla hack (máquina)"), emptyList()))
    }
    @Test fun s20() = guided("20_dia_b", day(1), GuidedState(Phase.PREVIEW))
    @Test fun s21() = guided("21_dia_c", day(2), GuidedState(Phase.PREVIEW))
    @Test fun s22() = guided("22_hombro", day(1), GuidedState(Phase.SET, target = coach.firstSet(6..8, 1..2, emptyList(), null)))
    @Test fun s24() = guided("24_hip", done(day(1), 4), GuidedState(Phase.SET, target = coach.firstSet(6..8, 1..2, emptyList(), null)))
    @Test fun s25() = guided("25_posterior", done(day(1), 11), GuidedState(Phase.SET, target = coach.firstSet(8..12, 0..1, emptyList(), null)))
    @Test fun s23() = sheet("23_cambios") { PlanChanges() }
    @Test fun s26() = guided("26_serie_con_imagen", done(a, 2), GuidedState(Phase.SET, target = up, kg = 42.5), images = true)
    @Test fun s27() = guided("27_bird_dog", a, GuidedState(Phase.WARM_UP, warmUpStep = 1))
}
