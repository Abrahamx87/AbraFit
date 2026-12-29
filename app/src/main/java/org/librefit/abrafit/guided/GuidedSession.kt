/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit.guided

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.librefit.enums.SetMode
import org.librefit.models.Weight
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet

enum class Phase { LOADING, PREVIEW, WARM_UP, SET, REST, DONE }

/** What the rest screen asks before showing what comes next. */
enum class Question { AMOUNT, RESERVE }

data class GuidedState(
    val phase: Phase = Phase.LOADING,
    val length: SessionLength = SessionLength.NORMAL,
    val current: SetRef? = null,
    val target: LoadTarget? = null,
    val kg: Double = 0.0,
    val warmUpStep: Int = 0,
    val approachesDone: Int = 0,
    val question: Question? = null,
    val lastSet: SetRef? = null,
    val restTotal: Int = 0,
    val coach: LoadCoach = LoadCoach("kg", 2.5, 1.0),
)

/**
 * The guided workout: one thing at a time. It only holds what is on screen; the sets live in the
 * running workout, which the owner saves continuously.
 */
class GuidedSession(
    private val scope: CoroutineScope,
    private val exercises: StateFlow<List<UiExerciseWithSets>>,
    private val restTime: StateFlow<Int>,
    private val coach: suspend () -> LoadCoach,
    private val history: suspend (idExerciseDC: String) -> Pair<List<PastSet>, Long?>,
    private val edit: ((List<UiExerciseWithSets>) -> List<UiExerciseWithSets>) -> Unit,
    private val startRest: (seconds: Int, nextUp: String) -> Unit,
) {
    companion object {
        /** Cardio and bird dog come before the approach sets of the first exercise. */
        const val GENERAL_STEPS = 2
    }

    private val _state = MutableStateFlow(GuidedState())
    val state = _state.asStateFlow()

    private var routine: List<UiExerciseWithSets> = emptyList()
    private var restRunning = false

    init {
        scope.launch {
            val loaded = exercises.first { it.isNotEmpty() }
            routine = loaded
            _state.update { it.copy(coach = coach()) }
            if (loaded.any { e -> e.sets.any { it.completed } }) {
                prepare()
                _state.update { it.copy(phase = if (it.current == null) Phase.DONE else Phase.SET) }
            } else {
                _state.update { it.copy(phase = Phase.PREVIEW) }
            }
        }
        scope.launch {
            restTime.collect { left ->
                if (left > 0) restRunning = true
                else if (restRunning) {
                    restRunning = false
                    // With a question open the set waits; it only takes one tap to answer.
                    if (_state.value.phase == Phase.REST && _state.value.question == null) showSet()
                }
            }
        }
    }

    fun exercise(id: Long?): UiExerciseWithSets? = exercises.value.firstOrNull { it.exercise.id == id }

    // ---- Before starting ----

    fun setLength(length: SessionLength) {
        edit { GuidedPlanner.withLength(routine, length) }
        _state.update { it.copy(length = length) }
    }

    fun start() {
        scope.launch {
            prepare()
            _state.update { it.copy(phase = Phase.WARM_UP, warmUpStep = 0) }
            startRest(if (_state.value.length == SessionLength.QUICK) 180 else 300, "Bird dog")
        }
    }

    fun nextWarmUpStep() {
        val current = _state.value.current ?: return
        val total = GENERAL_STEPS + GuidedPlanner.approaches(exercises.value, current.exerciseId).size
        startRest(0, "")
        if (_state.value.warmUpStep + 1 >= total) showSet()
        else _state.update { it.copy(warmUpStep = it.warmUpStep + 1) }
    }

    fun skipWarmUp() {
        startRest(0, "")
        showSet()
    }

    // ---- The set ----

    fun setWeight(kg: Double) = _state.update { it.copy(kg = kg.coerceIn(0.0, 999.0)) }

    fun finishSet() {
        val ref = _state.value.current ?: return
        val kg = _state.value.kg
        restRunning = false
        // Reps stay at 0 until answered: an unanswered set must never pass for a real result.
        change(ref.setId) { it.copy(completed = true, load = Weight.kilograms(kg), reps = 0, elapsedTime = 0, rir = null) }
        scope.launch {
            val next = GuidedPlanner.next(exercises.value)
            val seconds = next?.let { GuidedPlanner.rest(exercises.value, ref, it) } ?: 0
            _state.update {
                it.copy(phase = Phase.REST, question = Question.AMOUNT, lastSet = ref, restTotal = seconds, approachesDone = 0)
            }
            if (seconds > 0) {
                val name = exercise(next?.exerciseId)?.exerciseDC?.name.orEmpty()
                restRunning = true
                startRest(seconds, name)
            }
            prepare()
        }
    }

    // ---- The rest ----

    fun answerAmount(amount: Int) {
        val ref = _state.value.lastSet ?: return
        val exercise = exercise(ref.exerciseId) ?: return
        val timed = exercise.exercise.setMode == SetMode.DURATION
        change(ref.setId) { if (timed) it.copy(elapsedTime = amount) else it.copy(reps = amount) }
        // The reserve only changes the advice at the top of the range, so it is only asked there.
        val top = GuidedPlanner.repRange(exercise)?.last
        val askReserve = !timed && exercise.exercise.setMode == SetMode.LOAD && top != null && amount >= top
        if (askReserve) _state.update { it.copy(question = Question.RESERVE) } else answered()
    }

    fun answerReserve(rir: Int) {
        val ref = _state.value.lastSet ?: return
        change(ref.setId) { it.copy(rir = rir) }
        answered()
    }

    private fun answered() {
        scope.launch {
            prepare()
            _state.update { it.copy(question = null) }
            when {
                _state.value.current == null -> _state.update { it.copy(phase = Phase.DONE) }
                !restRunning && restTime.value == 0 -> showSet()
            }
        }
    }

    fun finishApproach() = _state.update { it.copy(approachesDone = it.approachesDone + 1) }

    fun startNow() {
        restRunning = false
        startRest(0, "")
        showSet()
    }

    /** The set was marked by mistake. */
    fun undo() {
        val ref = _state.value.lastSet ?: return
        restRunning = false
        startRest(0, "")
        change(ref.setId) { it.copy(completed = false, reps = 0, elapsedTime = 0, rir = null) }
        scope.launch {
            val kg = exercise(ref.exerciseId)?.sets?.firstOrNull { it.id == ref.setId }?.load?.inKilograms ?: 0.0
            prepare()
            _state.update { it.copy(phase = Phase.SET, question = null, lastSet = null, kg = kg) }
        }
    }

    // ---- When something does not go as planned ----

    fun postpone() = rearrange(GuidedPlanner::postpone)
    fun unpair() = rearrange(GuidedPlanner::unpair)
    fun skip() = rearrange(GuidedPlanner::skip)
    fun replace(with: UiExerciseWithSets) = rearrange { list, id ->
        list.map { e ->
            if (e.exercise.id != id) e else e.copy(
                exercise = e.exercise.copy(
                    idExerciseDC = with.exerciseDC.id,
                    setMode = with.exercise.setMode,
                    // Keep label and range; the tip was about the other exercise.
                    notes = e.exercise.notes.substringBefore('\n')
                ),
                exerciseDC = with.exerciseDC,
                sets = e.sets.map { s -> if (s.completed) s else s.copy(load = Weight.zero()) }.toImmutableList()
            )
        }
    }

    private fun rearrange(transform: (List<UiExerciseWithSets>, Long) -> List<UiExerciseWithSets>) {
        val id = _state.value.current?.exerciseId ?: return
        edit { transform(it, id) }
        scope.launch {
            prepare()
            _state.update {
                it.copy(
                    approachesDone = 0,
                    phase = when {
                        it.current == null && it.question == null -> Phase.DONE
                        else -> it.phase
                    },
                    warmUpStep = it.warmUpStep.coerceAtMost(GENERAL_STEPS)
                )
            }
        }
    }

    /** Sets may have changed in the full list: pick up from there. */
    fun refresh() {
        scope.launch {
            prepare()
            _state.update {
                when {
                    it.phase == Phase.PREVIEW && exercises.value.none { e -> e.sets.any { s -> s.completed } } -> it
                    it.current == null -> it.copy(phase = Phase.DONE, question = null)
                    it.phase == Phase.REST -> it.copy(question = null)
                    else -> it.copy(phase = Phase.SET, question = null)
                }
            }
        }
    }

    private fun showSet() = _state.update {
        it.copy(phase = if (it.current == null) Phase.DONE else Phase.SET, question = null)
    }

    private fun change(setId: Long, transform: (UiSet) -> UiSet) = edit { list ->
        list.map { e ->
            if (e.sets.none { it.id == setId }) e
            else e.copy(sets = e.sets.map { if (it.id == setId) transform(it) else it }.toImmutableList())
        }
    }

    /** Works out the next set and its weight, so it can be loaded on the machine while resting. */
    private suspend fun prepare() {
        val next = GuidedPlanner.next(exercises.value)
        val exercise = exercise(next?.exerciseId)
        if (next == null || exercise == null) {
            _state.update { it.copy(current = null, target = null) }
            return
        }
        val saved = exercise.sets.firstOrNull { it.id == next.setId }?.load?.inKilograms ?: 0.0
        val range = GuidedPlanner.repRange(exercise)
        if (range == null || exercise.exercise.setMode != SetMode.LOAD) {
            _state.update { it.copy(current = next, target = null, kg = saved) }
            return
        }
        val previous = exercise.sets.lastOrNull { it.completed }
        val advisor = _state.value.coach
        val target = if (previous != null) {
            advisor.followingSet(range, PastSet(previous.load.inKilograms, previous.reps, previous.rir)).let {
                // Not answered yet: same weight for now
                if (it.kg == null && previous.load.inKilograms > 0) it.copy(kg = previous.load.inKilograms, message = "Mismo peso que tu serie anterior.") else it
            }
        } else {
            val (past, days) = history(exercise.exerciseDC.id)
            advisor.firstSet(range, GuidedPlanner.rirRange(exercise), past, days)
        }
        _state.update { it.copy(current = next, target = target, kg = target.kg ?: saved) }
    }
}
