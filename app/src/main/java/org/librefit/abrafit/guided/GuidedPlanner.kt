/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit.guided

import kotlinx.collections.immutable.toImmutableList
import org.librefit.enums.SetMode
import org.librefit.enums.exercise.Mechanic
import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.UiExerciseWithSets
import kotlin.math.roundToInt

/** One working set in the order it is performed. */
data class SetRef(
    val exerciseId: Long,
    val setId: Long,
    val setNumber: Int,
    val setCount: Int,
    val block: Int,
    val superset: Boolean,
)

/** An approach (warm-up) set. [percent] is the share of the working load. */
data class Approach(val percent: Int, val reps: Int)

enum class SessionLength(val title: String, val detail: String) {
    QUICK("Rápida", "1 serie de cada ejercicio"),
    NORMAL("Normal", "Tu rutina completa"),
    LONG("Larga", "+1 serie en lo prioritario"),
}

/**
 * Everything the guided workout decides, as pure functions over the exercises of the running
 * workout. There is no hidden state: skipping, postponing and unpairing rewrite the running
 * workout itself, so leaving and coming back continues in the same place.
 */
object GuidedPlanner {

    private val LABEL = Regex("""Superserie\s+([A-Z])(\d)""")
    private val RANGE = Regex("""(\d+)\s*[–-]\s*(\d+)\s*reps""")
    private val SECONDS = Regex("""(\d+)\s*[–-]\s*(\d+)\s*seg""")
    private val RIR = Regex("""RIR\s*(\d)\s*[–-]\s*(\d)""")

    /** Average time under the bar for one set, used only for the time estimate. */
    private const val SET_SECONDS = 40

    fun supersetLetter(exercise: UiExerciseWithSets): String? =
        LABEL.find(exercise.exercise.notes)?.groupValues?.get(1)

    fun repRange(exercise: UiExerciseWithSets): IntRange? =
        RANGE.find(exercise.exercise.notes)?.let { it.groupValues[1].toInt()..it.groupValues[2].toInt() }

    fun secondsRange(exercise: UiExerciseWithSets): IntRange? =
        SECONDS.find(exercise.exercise.notes)?.let { it.groupValues[1].toInt()..it.groupValues[2].toInt() }

    fun rirRange(exercise: UiExerciseWithSets): IntRange? =
        RIR.find(exercise.exercise.notes)?.let { it.groupValues[1].toInt()..it.groupValues[2].toInt() }

    fun perSide(exercise: UiExerciseWithSets) = "por lado" in exercise.exercise.notes

    /** Consecutive exercises that share a superset letter form a block; the rest go alone. */
    fun blocks(exercises: List<UiExerciseWithSets>): List<List<UiExerciseWithSets>> {
        val result = mutableListOf<MutableList<UiExerciseWithSets>>()
        exercises.filter { it.sets.isNotEmpty() }.forEach { exercise ->
            val letter = supersetLetter(exercise)
            val last = result.lastOrNull()
            if (letter != null && last != null && supersetLetter(last.last()) == letter) last += exercise
            else result += mutableListOf(exercise)
        }
        return result
    }

    /** A1, A2, A1, A2… then the next block. */
    fun sequence(exercises: List<UiExerciseWithSets>): List<SetRef> =
        blocks(exercises).flatMapIndexed { index, block ->
            (0 until block.maxOf { it.sets.size }).flatMap { round ->
                block.filter { round < it.sets.size }.map { exercise ->
                    SetRef(
                        exerciseId = exercise.exercise.id,
                        setId = exercise.sets[round].id,
                        setNumber = round + 1,
                        setCount = exercise.sets.size,
                        block = index,
                        superset = block.size > 1
                    )
                }
            }
        }

    fun next(exercises: List<UiExerciseWithSets>): SetRef? {
        val completed = exercises.flatMap { it.sets }.filter { it.completed }.map { it.id }.toSet()
        return sequence(exercises).firstOrNull { it.setId !in completed }
    }

    /**
     * Approach sets for the first working set of an exercise.
     *
     * A heavy compound whose muscle is still cold gets two (50 % × 6, 75 % × 4); if the muscle
     * already worked today, or the exercise is an isolation, one is enough; an isolation for a
     * muscle that is already warm gets none.
     */
    fun approaches(exercises: List<UiExerciseWithSets>, exerciseId: Long): List<Approach> {
        val order = sequence(exercises)
        val exercise = exercises.firstOrNull { it.exercise.id == exerciseId } ?: return emptyList()
        if (exercise.exercise.setMode != SetMode.LOAD || exercise.sets.any { it.completed }) return emptyList()

        val before = order.takeWhile { it.exerciseId != exerciseId }.map { it.exerciseId }.distinct()
            .mapNotNull { id -> exercises.firstOrNull { it.exercise.id == id } }
        val warm: Set<Muscle> = before.flatMap { it.exerciseDC.primaryMuscles + it.exerciseDC.secondaryMuscles }.toSet()
        val isWarm = exercise.exerciseDC.primaryMuscles.any { it in warm }
        val isCompound = exercise.exerciseDC.mechanic == Mechanic.COMPOUND
        return when {
            isCompound && !isWarm -> listOf(Approach(50, 6), Approach(75, 4))
            isCompound || !isWarm -> listOf(Approach(75, 4))
            else -> emptyList()
        }
    }

    /**
     * Rest between two sets, in seconds.
     *
     * Inside a superset: what the routine says (60 s to change exercise, 120 s to repeat). The same
     * muscle therefore rests about 3 min 40 s. When approach sets are due in that rest it grows, so
     * they fit without rushing.
     */
    fun rest(exercises: List<UiExerciseWithSets>, from: SetRef, to: SetRef): Int {
        val source = exercises.first { it.exercise.id == from.exerciseId }
        val approaches = approaches(exercises, to.exerciseId).size
        return when {
            from.exerciseId == to.exerciseId -> {
                val minimum = if (source.exerciseDC.mechanic == Mechanic.COMPOUND) 150 else 90
                source.exercise.restTime.coerceAtLeast(minimum)
            }

            from.block == to.block -> {
                val base = source.exercise.restTime.takeIf { it > 0 } ?: 60
                if (approaches > 0) base.coerceAtLeast(60 + 30 * approaches) else base
            }

            else -> 120.coerceAtLeast(90 + 30 * approaches)
        }
    }

    /** Whole session in minutes: general warm-up, approach sets, sets and rests. */
    fun estimateMinutes(exercises: List<UiExerciseWithSets>): Int {
        val fresh = exercises.map { e -> e.copy(sets = e.sets.map { it.copy(completed = false) }.toImmutableList()) }
        val order = sequence(fresh)
        if (order.isEmpty()) return 0
        val rests = order.zipWithNext().sumOf { (a, b) ->
            val before = order.takeWhile { it != b }.map { it.setId }.toSet()
            val state = fresh.map { e -> e.copy(sets = e.sets.map { it.copy(completed = it.id in before) }.toImmutableList()) }
            rest(state, a, b)
        }
        val warmUp = 7 * 60 + approaches(fresh, order.first().exerciseId).size * 60
        return ((warmUp + rests + order.size * SET_SECONDS) / 60.0).roundToInt()
    }

    /** The routine cut or extended to the time available today. Completed sets are never removed. */
    fun withLength(exercises: List<UiExerciseWithSets>, length: SessionLength): List<UiExerciseWithSets> = when (length) {
        SessionLength.NORMAL -> exercises
        SessionLength.QUICK -> exercises.map { it.copy(sets = it.sets.take(1).toImmutableList()) }
        SessionLength.LONG -> {
            // Whole blocks only, so a superset never ends with one exercise waiting for the other.
            val priority = blocks(exercises).filter { block -> block.any { "Prioridad" in it.exercise.notes } }
                .flatten().map { it.exercise.id }.toSet()
            exercises.map { e ->
                if (e.exercise.id !in priority || e.sets.isEmpty()) e
                else e.copy(sets = (e.sets + e.sets.last().copy(id = kotlin.random.Random.nextLong())).toImmutableList())
            }
        }
    }

    private fun solo(exercise: UiExerciseWithSets): UiExerciseWithSets = exercise.copy(
        exercise = exercise.exercise.copy(
            notes = exercise.exercise.notes.replace(LABEL, "Sola"),
            restTime = if (exercise.exerciseDC.mechanic == Mechanic.COMPOUND) 180 else 120
        )
    )

    /** Machine taken: that exercise goes to the end, alone; its partner carries on alone too. */
    fun postpone(exercises: List<UiExerciseWithSets>, exerciseId: Long): List<UiExerciseWithSets> {
        val block = blocks(exercises).firstOrNull { b -> b.any { it.exercise.id == exerciseId } } ?: return exercises
        val ids = block.map { it.exercise.id }.toSet()
        val updated = exercises.map { if (it.exercise.id in ids && block.size > 1) solo(it) else it }
        return updated.filter { it.exercise.id != exerciseId } + updated.first { it.exercise.id == exerciseId }
    }

    /** Both exercises of the superset, one after the other with full rests. */
    fun unpair(exercises: List<UiExerciseWithSets>, exerciseId: Long): List<UiExerciseWithSets> {
        val block = blocks(exercises).firstOrNull { b -> b.any { it.exercise.id == exerciseId } } ?: return exercises
        val ids = block.map { it.exercise.id }.toSet()
        return exercises.map { if (it.exercise.id in ids) solo(it) else it }
    }

    /** Leaves out what is pending of an exercise; the sets already done stay. */
    fun skip(exercises: List<UiExerciseWithSets>, exerciseId: Long): List<UiExerciseWithSets> =
        exercises.mapNotNull { e ->
            if (e.exercise.id != exerciseId) e
            else e.copy(sets = e.sets.filter { it.completed }.toImmutableList()).takeIf { it.sets.isNotEmpty() }
        }
}
