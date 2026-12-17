/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.librefit.db.entity.Exercise
import org.librefit.db.entity.Set
import org.librefit.db.entity.Workout
import org.librefit.db.relations.ExerciseWithSets
import org.librefit.db.relations.WorkoutWithExercisesAndSets
import org.librefit.db.repository.DatasetRepository
import org.librefit.db.repository.WorkoutRepository
import org.librefit.enums.SetMode
import org.librefit.enums.WorkoutState
import kotlin.time.Duration.Companion.seconds

/**
 * Preloads Abraham's Full Body A-B-C routines the first time the app runs.
 *
 * Supersets: A1 → 60 s → A2 → 2 min → repeat. LibreFit has no superset entity, so the
 * pairing lives in the notes and in the rest time of each exercise (60 s after A1,
 * 120 s after A2). Heavy compounds done alone rest 3 min (180 s).
 *
 * Rep ranges are written as "6–8 reps" in the notes: the workout summary reads them to
 * tell you when to add load (double progression).
 */
object AbraFitSeeder {

    private data class Item(
        val id: String,
        val reps: String,
        val label: String,
        val rest: Int,
        val tip: String = "",
        val mode: SetMode = SetMode.LOAD,
        val sets: Int = 2,
    )

    private const val COMPOUND = "6–8 reps · RIR 1–2"
    private const val ISOLATION = "8–12 reps · RIR 0–1"

    private val dayA = "Día A · Full Body" to listOf(
        Item("Hack_Squat", COMPOUND, "Sola", 180, "Espalda bien apoyada en el respaldo. 1–2 series de aproximación antes."),
        Item("Incline_Dumbbell_Press", COMPOUND, "Superserie A1", 60, "Aproximación ligera antes de la primera serie."),
        Item("Seated_Leg_Curl", ISOLATION, "Superserie A2", 120, "Cadera pegada al asiento; baja lento (2–3 s)."),
        Item("Lying_T-Bar_Row", COMPOUND, "Superserie B1", 60, "Pecho apoyado: cero carga en la zona lumbar."),
        Item("Standing_Calf_Raises", ISOLATION, "Superserie B2", 120, "Pausa de 1 s abajo, estirado."),
        Item("Side_Lateral_Raise", ISOLATION, "Superserie C1", 60),
        Item("Cable_Rope_Overhead_Triceps_Extension", ISOLATION, "Superserie C2", 120, "Codos arriba: trabaja la cabeza larga en estiramiento."),
    )

    private val dayB = "Día B · Full Body" to listOf(
        Item("Wide-Grip_Lat_Pulldown", COMPOUND, "Superserie A1", 60, "Aproximación ligera antes."),
        Item("Leg_Extensions", ISOLATION, "Superserie A2", 120),
        Item("Barbell_Bench_Press_-_Medium_Grip", COMPOUND, "Superserie B1", 60, "1–2 series de aproximación."),
        Item("Seated_Cable_Rows", COMPOUND, "Superserie B2", 120, "Torso quieto, sin balancearte con la espalda baja."),
        Item("Barbell_Hip_Thrust", COMPOUND, "Sola", 180, "Barbilla al pecho y costillas abajo: sin hiperextender la lumbar."),
        Item("Butterfly", ISOLATION, "Superserie C1", 60),
        Item("Incline_Dumbbell_Curl", ISOLATION, "Superserie C2", 120, "Brazo detrás del cuerpo: bíceps en estiramiento."),
        Item("Cable_Rear_Delt_Fly", ISOLATION, "Superserie D1", 60),
        Item("Pallof_Press", "10–12 reps por lado · RIR 1–2", "Superserie D2", 120, "Core anti-rotación, amigable con la espalda baja."),
    )

    private val dayC = "Día C · Full Body" to listOf(
        Item("One-Arm_Dumbbell_Row", COMPOUND, "Superserie A1", 60, "Mano y rodilla en el banco para apoyar la espalda."),
        Item("Leg_Extensions", ISOLATION, "Superserie A2", 120),
        Item("Seated_Leg_Curl", ISOLATION, "Superserie B1", 60),
        Item("Side_Lateral_Raise", ISOLATION, "Superserie B2", 120),
        Item("Barbell_Hip_Thrust", COMPOUND, "Sola", 180, "Barbilla al pecho y costillas abajo."),
        Item("Triceps_Pushdown_-_Rope_Attachment", ISOLATION, "Superserie C1", 60),
        Item("Hammer_Curls", ISOLATION, "Superserie C2", 120),
        Item("Standing_Calf_Raises", ISOLATION, "Superserie D1", 60),
        Item(
            "Bird_Dog", "6–8 reps por lado · pausa 8–10 s", "Superserie D2", 120,
            "McGill Big 3: curl-up McGill, plancha lateral y bird dog. Protege la zona lumbar.",
            mode = SetMode.BODYWEIGHT
        ),
    )

    private const val BEGINNER_COMPOUND = "10–12 reps · RIR 2–3"
    private const val BEGINNER_ISOLATION = "12–15 reps · RIR 2–3"

    private fun beginnerA(lumbar: Boolean) = "Principiante A" to listOf(
        if (lumbar) Item("Goblet_Squat", BEGINNER_COMPOUND, "", 120, "Espalda recta y pecho arriba.", sets = 3)
        else Item("Leg_Press", BEGINNER_COMPOUND, "", 120, "Cadera siempre pegada al asiento.", sets = 3),
        Item("Leverage_Chest_Press", BEGINNER_COMPOUND, "", 120, sets = 3),
        Item("Wide-Grip_Lat_Pulldown", BEGINNER_COMPOUND, "", 120, sets = 3),
        Item("Seated_Leg_Curl", BEGINNER_ISOLATION, "", 90, sets = 2),
        Item("Leverage_Shoulder_Press", BEGINNER_COMPOUND, "", 90, sets = 2),
        Item("Dead_Bug", "8–10 reps por lado", "", 60, mode = SetMode.BODYWEIGHT, sets = 2),
    )

    private fun beginnerB(lumbar: Boolean) = "Principiante B" to listOf(
        Item("Goblet_Squat", BEGINNER_COMPOUND, "", 120, sets = 3),
        Item("Seated_Cable_Rows", BEGINNER_COMPOUND, "", 120, sets = 3),
        Item("Incline_Dumbbell_Press", BEGINNER_COMPOUND, "", 120, sets = 3),
        Item("Leg_Extensions", BEGINNER_ISOLATION, "", 90, sets = 2),
        Item("Dumbbell_Bicep_Curl", BEGINNER_ISOLATION, "", 60, sets = 2),
        Item("Triceps_Pushdown_-_Rope_Attachment", BEGINNER_ISOLATION, "", 60, sets = 2),
        if (lumbar) Item("Bird_Dog", "6–8 reps por lado · pausa 8–10 s", "", 60, mode = SetMode.BODYWEIGHT, sets = 2)
        else Item("Plank", "20–40 segundos", "", 60, mode = SetMode.DURATION, sets = 2),
    )

    enum class Plan { BEGINNER, FULL_BODY_ABC }

    /** The routines a plan creates, for the plan picker to show. */
    fun preview(plan: Plan, lumbar: Boolean): List<Pair<String, Int>> =
        routinesOf(plan, lumbar).map { (title, items) -> title to items.size }

    private fun routinesOf(plan: Plan, lumbar: Boolean) = when (plan) {
        Plan.BEGINNER -> listOf(beginnerA(lumbar), beginnerB(lumbar))
        Plan.FULL_BODY_ABC -> listOf(dayA, dayB, dayC)
    }

    /** Creates the plan's routines first in the list; the person's own routines go after them. */
    suspend fun seedPlan(
        plan: Plan,
        lumbar: Boolean,
        workoutRepository: WorkoutRepository,
        datasetRepository: DatasetRepository,
    ) {
        val dataset = withTimeoutOrNull(60.seconds) {
            datasetRepository.dataset.first { it.isNotEmpty() }
        } ?: return
        val known = dataset.map { it.id }.toHashSet()
        val routines = routinesOf(plan, lumbar)

        val existing = workoutRepository.routines.first()
        workoutRepository.updateWorkoutPositions(
            existing.sortedBy { it.position }.mapIndexed { i, w -> w.copy(position = i + routines.size) }
        )

        val routineNote = when (plan) {
            Plan.BEGINNER -> "Plan principiante: alterna A y B cada vez que vayas. Toca un ejercicio para ver cómo hacerlo."
            Plan.FULL_BODY_ABC -> "Rotación A→B→C. Superseries: A1 → 60 s → A2 → 2 min → repite."
        }

        routines.forEachIndexed { index, (title, items) ->
            workoutRepository.addWorkoutWithExercisesAndSets(
                WorkoutWithExercisesAndSets(
                    workout = Workout(
                        id = 0,
                        title = title,
                        state = WorkoutState.ROUTINE,
                        position = index,
                        notes = routineNote
                    ),
                    exercisesWithSets = items
                        .filter { it.id in known }
                        .mapIndexed { position, item ->
                            ExerciseWithSets(
                                exercise = Exercise(
                                    idExerciseDC = item.id,
                                    notes = buildString {
                                        if (item.label.isNotBlank()) {
                                            append(item.label)
                                            append(" · ")
                                        }
                                        append(item.sets)
                                        append(" × ")
                                        append(item.reps)
                                        if (item.tip.isNotBlank()) {
                                            append("\n")
                                            append(item.tip)
                                        }
                                    },
                                    setMode = item.mode,
                                    restTime = item.rest,
                                    position = position
                                ),
                                sets = List(item.sets) { Set() }
                            )
                        }
                )
            )
        }
    }
}
