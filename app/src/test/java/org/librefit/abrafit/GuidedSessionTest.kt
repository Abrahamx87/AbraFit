package org.librefit.abrafit

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.*
import org.librefit.abrafit.guided.*
import org.librefit.enums.exercise.*
import org.librefit.models.Weight
import org.librefit.ui.models.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class GuidedSessionTest {
    private fun ex(id: Long, label: String, muscle: Muscle, rest: Int) = UiExerciseWithSets(
        UiExercise(id = id, idExerciseDC = "e$id", notes = "$label · 2 × 6–8 reps · RIR 1–2", restTime = rest),
        List(2) { UiSet(id = id * 10 + it) }.toImmutableList(),
        UiExerciseDC(id = "e$id", name = "E$id", mechanic = Mechanic.COMPOUND, primaryMuscles = persistentListOf(muscle))
    )

    private val exercises = MutableStateFlow(
        listOf(ex(1, "Superserie A1", Muscle.CHEST, 60), ex(2, "Superserie A2", Muscle.LATS, 120))
    )
    private val rest = MutableStateFlow(0)
    private var past = mapOf("e1" to (listOf(PastSet(60.0, 8), PastSet(60.0, 8)) to 3L))

    private fun TestScope.session() = GuidedSession(
        backgroundScope, exercises, rest, { LoadCoach("kg", 2.5, 1.0) },
        { past[it] ?: (emptyList<PastSet>() to null) },
        { t -> exercises.update(t) }, { s, _ -> rest.value = s }
    ).also { runCurrent() }

    private fun set(id: Long) = exercises.value.flatMap { it.sets }.first { it.id == id }

    @Test fun wholeWorkout() = runTest {
        val s = session()
        assertEquals(Phase.PREVIEW, s.state.value.phase)
        s.start(); runCurrent()
        assertEquals(300, rest.value)
        repeat(4) { s.nextWarmUpStep(); runCurrent() } // cardio, bird dog, two approaches
        assertEquals(Phase.SET, s.state.value.phase)
        assertEquals(0, rest.value)
        assertEquals(62.5, s.state.value.kg) // hit the top last time

        s.finishSet(); runCurrent()
        assertEquals(Phase.REST, s.state.value.phase)
        assertEquals(120, rest.value)
        assertEquals(0, set(10).reps) // unanswered is never recorded as a result
        assertEquals(20L, s.state.value.current!!.setId)
        assertEquals(Advice.FIND, s.state.value.target!!.advice)
        s.answerAmount(7); runCurrent() // below the top: reserve is not asked
        assertNull(s.state.value.question)
        assertEquals(7, set(10).reps); assertEquals(62.5, set(10).load.inKilograms)
        rest.value = 0; runCurrent()
        assertEquals(Phase.SET, s.state.value.phase)

        s.setWeight(40.0); s.finishSet(); runCurrent()
        s.answerAmount(9); runCurrent()
        assertEquals(Question.RESERVE, s.state.value.question)
        rest.value = 0; runCurrent()
        assertEquals(Phase.REST, s.state.value.phase) // waits for the answer
        s.answerReserve(3); runCurrent()
        assertEquals(Phase.SET, s.state.value.phase)
        assertEquals(11L, s.state.value.current!!.setId); assertEquals(62.5, s.state.value.kg)

        s.finishSet(); runCurrent(); s.answerAmount(6); runCurrent(); s.startNow(); runCurrent()
        assertEquals(21L, s.state.value.current!!.setId)
        assertEquals(42.5, s.state.value.kg) // three in reserve: goes up
        s.finishSet(); runCurrent()
        assertEquals(Phase.REST, s.state.value.phase)
        s.answerAmount(7); runCurrent()
        assertEquals(Phase.DONE, s.state.value.phase)
        assertEquals(listOf(null, 3), listOf(set(10).rir, set(20).rir))
    }

    @Test fun undoAndRearrange() = runTest {
        val s = session(); s.start(); runCurrent(); s.skipWarmUp(); runCurrent()
        s.finishSet(); runCurrent(); s.undo(); runCurrent()
        assertEquals(Phase.SET, s.state.value.phase); assertFalse(set(10).completed); assertEquals(0, rest.value)
        assertEquals(62.5, s.state.value.kg)
        s.postpone(); runCurrent()
        assertEquals(20L, s.state.value.current!!.setId)
        s.skip(); runCurrent(); assertEquals(10L, s.state.value.current!!.setId)
        s.skip(); runCurrent(); assertEquals(Phase.DONE, s.state.value.phase)
    }

    @Test fun resumesWhereItWas() = runTest {
        exercises.update { l -> l.map { e -> e.copy(sets = e.sets.map { if (it.id == 10L) it.copy(completed = true, reps = 8, load = Weight.kilograms(60.0)) else it }.toImmutableList()) } }
        val s = session()
        assertEquals(Phase.SET, s.state.value.phase); assertEquals(20L, s.state.value.current!!.setId)
    }
}
