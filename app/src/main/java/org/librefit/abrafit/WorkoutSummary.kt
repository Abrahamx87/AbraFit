/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.first
import org.librefit.db.relations.WorkoutWithExercisesAndSets
import org.librefit.db.repository.WorkoutRepository
import org.librefit.enums.SetMode
import org.librefit.helpers.DataHelper
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.mappers.toEntity
import org.librefit.db.entity.Workout

/** A personal record: best estimated 1RM (Epley) or most reps for bodyweight. */
@Immutable
data class PersonalRecord(val exerciseName: String, val detail: String)

/** Results shown when a workout ends. */
@Immutable
data class WorkoutSummary(
    val completedSets: Int,
    val totalSets: Int,
    val totalReps: Int,
    val volumeChangePercent: Int?,
    val repsChange: Int?,
    val records: List<PersonalRecord>,
    val increaseLoad: List<String>,
    val belowRange: List<String>,
)

object WorkoutSummaryCalculator {

    private val RANGE = Regex("""(\d+)\s*[–-]\s*(\d+)\s*reps""")

    /** Epley estimated one-rep max. */
    private fun e1rm(kg: Double, reps: Int): Double = kg * (1 + reps / 30.0)

    private fun formatKg(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)

    suspend fun calculate(
        runningWorkoutId: Long,
        routineId: Long,
        exercises: List<UiExerciseWithSets>,
        workoutRepository: WorkoutRepository,
        dataHelper: DataHelper,
    ): WorkoutSummary {
        val completedSets = exercises.sumOf { e -> e.sets.count { it.completed } }
        val totalSets = exercises.sumOf { it.sets.size }
        val totalReps = exercises.sumOf { e -> e.sets.filter { it.completed }.sumOf { it.reps } }

        // Compare with the last time this same routine was done
        val previous = runCatching {
            workoutRepository.getCompletedWorkoutsWithExercisesAndSetsFromRoutine(routineId)
                .filter { it.workout.id != runningWorkoutId }
                .maxByOrNull { it.workout.completed }
        }.getOrNull()

        val currentVolume = dataHelper.fetchVolumeFromWorkout(
            WorkoutWithExercisesAndSets(Workout(), exercises.map { it.toEntity() })
        ).inKilograms

        var volumeChange: Int? = null
        var repsChange: Int? = null
        if (previous != null) {
            val previousVolume = dataHelper.fetchVolumeFromWorkout(previous).inKilograms
            if (previousVolume > 0.0) {
                volumeChange = (((currentVolume - previousVolume) / previousVolume) * 100).toInt()
            }
            val previousReps = previous.exercisesWithSets.sumOf { e ->
                e.sets.filter { it.completed }.sumOf { it.reps }
            }
            // A past workout without reps written down is not a comparison
            if (previousReps > 0) repsChange = totalReps - previousReps
        }

        val records = mutableListOf<PersonalRecord>()
        val increaseLoad = mutableListOf<String>()
        val belowRange = mutableListOf<String>()

        for (exercise in exercises) {
            val done = exercise.sets.filter { it.completed && it.reps > 0 }
            if (done.isEmpty()) continue
            val name = exercise.exerciseDC.name
            val mode = exercise.exercise.setMode

            // Double progression: every set at the top of the range -> add load next time
            RANGE.find(exercise.exercise.notes)?.let { match ->
                val low = match.groupValues[1].toInt()
                val top = match.groupValues[2].toInt()
                val allDone = exercise.sets.all { it.completed }
                when {
                    allDone && done.all { it.reps >= top } -> increaseLoad += name
                    done.any { it.reps < low } -> belowRange += name
                }
            }

            // Personal records against your own history
            val history = runCatching {
                workoutRepository
                    .getCompletedWorkoutsWithExercisesWithIdExerciseDC(exercise.exercise.idExerciseDC)
                    .first()
                    .filter { it.workout.id != runningWorkoutId }
                    .flatMap { w -> w.exercisesWithSets.filter { it.exercise.idExerciseDC == exercise.exercise.idExerciseDC } }
                    .flatMap { it.sets.filter { s -> s.completed && s.reps > 0 } }
            }.getOrDefault(emptyList())
            if (history.isEmpty()) continue

            when (mode) {
                SetMode.LOAD, SetMode.BODYWEIGHT_WITH_LOAD -> {
                    val best = done.filter { it.load.inKilograms > 0 }
                        .maxByOrNull { e1rm(it.load.inKilograms, it.reps) } ?: continue
                    val bestNow = e1rm(best.load.inKilograms, best.reps)
                    val bestBefore = history.maxOfOrNull { e1rm(it.load.inKilograms, it.reps) } ?: 0.0
                    if (bestBefore > 0 && bestNow > bestBefore + 0.01) {
                        records += PersonalRecord(
                            name,
                            "${formatKg(best.load.inKilograms)} kg × ${best.reps} · 1RM est. ${formatKg(bestNow)} kg"
                        )
                    }
                }
                SetMode.BODYWEIGHT -> {
                    val bestNow = done.maxOf { it.reps }
                    if (bestNow > history.maxOf { it.reps }) {
                        records += PersonalRecord(name, "$bestNow reps")
                    }
                }
                SetMode.DURATION -> Unit
            }
        }

        return WorkoutSummary(
            completedSets = completedSets,
            totalSets = totalSets,
            totalReps = totalReps,
            volumeChangePercent = volumeChange,
            repsChange = repsChange,
            records = records,
            increaseLoad = increaseLoad,
            belowRange = belowRange,
        )
    }
}
