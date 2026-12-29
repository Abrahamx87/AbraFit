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
import org.librefit.models.Weight
import kotlin.time.Duration.Companion.seconds

/**
 * Abraham's Full Body A-B-C, version 4. It uses only the exercises of his own
 * routine ("Rutina de Hipertrofia Pro"), all of them at least once a week. The reason for every position is in [Why].
 *
 * Rules: each day a different muscle goes first; compounds before the isolations that share their
 * muscles; supersets pair opposite or unrelated muscles; no leg press or deadlift, and rows are
 * always supported. Superset pairs live in the notes ("Superserie A1") and in the rest time: 60 s
 * to change exercise, 120 s to repeat. "Prioridad" marks what grows in the long session.
 *
 * Direct sets per week (normal / long): chest 6/9, back 10/15, side delts 4/6, shoulder press 2/3,
 * rear delts 2, quads 4, hamstrings 4/5, glutes 2 plus abductor 2, adductor 2, biceps 4, triceps 4, calves 4.
 */
object AbraFitSeeder {

    /** Raise it when the A-B-C routines change: the app then offers the update. */
    const val PLAN_VERSION = 4

    private data class Item(
        val id: String,
        val reps: String,
        val label: String,
        val rest: Int,
        val tip: String = "",
        val mode: SetMode = SetMode.LOAD,
        val sets: Int = 2,
        val priority: Boolean = false,
    )

    private const val COMPOUND = "6–8 reps · RIR 1–2"
    private const val ISOLATION = "8–12 reps · RIR 0–1"

    private val dayA = "Día A · Full Body" to listOf(
        Item("Hack_Squat", COMPOUND, "Sola", 180, "Espalda y cadera pegadas al respaldo."),
        Item("Incline_Dumbbell_Press", COMPOUND, "Superserie A1", 60, "Codos a 45° del cuerpo.", priority = true),
        Item("Lying_T-Bar_Row", COMPOUND, "Superserie A2", 120, "Pecho siempre pegado al apoyo.", priority = true),
        Item("Seated_Leg_Curl", ISOLATION, "Superserie B1", 60, "Cadera pegada al asiento y baja lento.", priority = true),
        Item("Side_Lateral_Raise", ISOLATION, "Superserie B2", 120, "Sube hasta el hombro, sin impulso.", priority = true),
        Item("Cable_Rope_Overhead_Triceps_Extension", ISOLATION, "Superserie C1", 60, "Codos arriba y quietos."),
        Item("Standing_Calf_Raises", ISOLATION, "Superserie C2", 120, "Pausa de 1 segundo abajo."),
    )

    private val dayB = "Día B · Full Body" to listOf(
        Item("Machine_Shoulder_Military_Press", COMPOUND, "Superserie A1", 60, "Espalda pegada al respaldo; no la arquees.", priority = true),
        Item("Wide-Grip_Lat_Pulldown", COMPOUND, "Superserie A2", 120, "Lleva los codos hacia abajo, sin echarte atrás.", priority = true),
        Item("Machine_Hip_Thrust", COMPOUND, "Sola", 180, "Barbilla al pecho y costillas abajo; no arquees la espalda."),
        Item("Butterfly", ISOLATION, "Superserie B1", 60, "Codos un poco doblados todo el tiempo.", priority = true),
        Item("Leverage_Iso_Row", COMPOUND, "Superserie B2", 120, "Pecho pegado al apoyo.", priority = true),
        Item("Incline_Dumbbell_Curl", ISOLATION, "Superserie C1", 60, "Deja el brazo colgar detrás del cuerpo."),
        Item("Reverse_Machine_Flyes", ISOLATION, "Superserie C2", 120, "En la peck deck, sentado al revés. Pecho pegado al respaldo."),
        Item("Thigh_Adductor", ISOLATION, "Superserie D1", 60, "Cierra lento y regresa controlando."),
        Item("Thigh_Abductor", ISOLATION, "Superserie D2", 120, "Abre sin despegar la espalda."),
    )

    private val dayC = "Día C · Full Body" to listOf(
        Item("Incline_Dumbbell_Press", COMPOUND, "Superserie A1", 60, "Codos a 45° del cuerpo.", priority = true),
        Item("V-Bar_Pulldown", COMPOUND, "Superserie A2", 120, "Palmas viéndose; codos hacia abajo.", priority = true),
        Item("Leg_Extensions", ISOLATION, "Superserie B1", 60, "Aprieta 1 segundo arriba."),
        Item("Seated_Leg_Curl", ISOLATION, "Superserie B2", 120, "Cadera pegada al asiento y baja lento."),
        Item("Standing_Low-Pulley_Deltoid_Raise", "8–12 reps por lado · RIR 0–1", "Superserie C1", 60, "Sube hasta el hombro, sin impulso.", priority = true),
        Item("One-Arm_Dumbbell_Row", "6–8 reps por lado · RIR 1–2", "Superserie C2", 120, "Mano y rodilla en el banco.", priority = true),
        Item("Triceps_Pushdown", ISOLATION, "Superserie D1", 60, "Codos pegados al cuerpo."),
        Item("Hammer_Curls", ISOLATION, "Superserie D2", 120, "Codos pegados al cuerpo."),
        Item("Standing_Calf_Raises", ISOLATION, "Sola", 90, "Pausa de 1 segundo abajo."),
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
                    exercisesWithSets = build(items, known)
                )
            )
        }
    }

    private fun build(
        items: List<Item>,
        known: kotlin.collections.Set<String>,
        loads: Map<String, List<Weight>> = emptyMap(),
    ): List<ExerciseWithSets> = items.filter { it.id in known }.mapIndexed { position, item ->
        ExerciseWithSets(
            exercise = Exercise(
                idExerciseDC = item.id,
                notes = buildString {
                    if (item.label.isNotBlank()) append(item.label).append(" · ")
                    append(item.sets).append(" × ").append(item.reps)
                    if (item.priority) append(" · Prioridad")
                    if (item.tip.isNotBlank()) append("\n").append(item.tip)
                },
                setMode = item.mode,
                restTime = item.rest,
                position = position
            ),
            sets = List(item.sets) { i ->
                val saved = loads[item.id].orEmpty()
                Set(load = saved.getOrNull(i) ?: saved.lastOrNull() ?: Weight.zero())
            }
        )
    }

    /** The exercises of day A (0), B (1) or C (2), for screenshots and tests. */
    internal fun demo(day: Int, known: kotlin.collections.Set<String>) = build(listOf(dayA, dayB, dayC)[day].second, known)

    private fun matching(title: String) =
        listOf(dayA, dayB, dayC).firstOrNull { title.startsWith(it.first.take(5)) }

    fun isPlanRoutine(title: String): Boolean = matching(title) != null

    /**
     * Rewrites the exercises of the A-B-C routines in place. The routines keep their id, so the
     * rotation and every past workout stay as they are, and the saved loads are carried over.
     */
    suspend fun upgradePlan(workoutRepository: WorkoutRepository, datasetRepository: DatasetRepository) {
        val dataset = withTimeoutOrNull(60.seconds) {
            datasetRepository.dataset.first { it.isNotEmpty() }
        } ?: return
        val known = dataset.map { it.id }.toHashSet()
        workoutRepository.routines.first().forEach { routine ->
            val (_, items) = matching(routine.title) ?: return@forEach
            val current = workoutRepository.getWorkoutWithExercisesAndSets(routine.id)
            val loads = current.exercisesWithSets.associate { e ->
                e.exerciseDC.id to e.sets.map { it.load }.filter { it.inKilograms > 0 }
            }
            workoutRepository.addWorkoutWithExercisesAndSets(
                WorkoutWithExercisesAndSets(
                    workout = routine.copy(notes = "Rotación A→B→C. Superseries: A1 → 60 s → A2 → 2 min → repite."),
                    exercisesWithSets = build(items, known, loads)
                )
            )
        }
    }
}
