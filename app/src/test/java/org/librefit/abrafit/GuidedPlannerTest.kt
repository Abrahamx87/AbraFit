package org.librefit.abrafit

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.librefit.abrafit.guided.*
import org.librefit.enums.exercise.Mechanic
import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.*
import kotlin.test.*

class GuidedPlannerTest {
    private fun ex(id: Long, label: String, muscle: Muscle, compound: Boolean, rest: Int, sets: Int = 2, extra: String = "") =
        UiExerciseWithSets(
            exercise = UiExercise(id = id, notes = "$label · 2 × 6–8 reps · RIR 1–2$extra", restTime = rest),
            sets = List(sets) { UiSet(id = id * 10 + it) }.toImmutableList(),
            exerciseDC = UiExerciseDC(
                id = "$id", mechanic = if (compound) Mechanic.COMPOUND else Mechanic.ISOLATION,
                primaryMuscles = persistentListOf(muscle)
            )
        )

    private val day = listOf(
        ex(1, "Sola", Muscle.QUADRICEPS, true, 180),
        ex(2, "Superserie A1", Muscle.CHEST, true, 60, extra = " · Prioridad"),
        ex(3, "Superserie A2", Muscle.MIDDLE_BACK, true, 120),
        ex(4, "Superserie B1", Muscle.CHEST, false, 60),
        ex(5, "Superserie B2", Muscle.CALVES, false, 120),
    )

    private fun done(list: List<UiExerciseWithSets>, vararg ids: Long) = list.map { e ->
        e.copy(sets = e.sets.map { if (it.id in ids) it.copy(completed = true) else it }.toImmutableList())
    }

    @Test fun supersetsAlternate() = assertEquals(
        listOf(10L, 11, 20, 30, 21, 31, 40, 50, 41, 51), GuidedPlanner.sequence(day).map { it.setId })

    @Test fun approachesDependOnWhatIsWarm() {
        assertEquals(2, GuidedPlanner.approaches(day, 1).size)
        assertEquals(2, GuidedPlanner.approaches(day, 2).size)
        assertEquals(0, GuidedPlanner.approaches(day, 4).size) // chest already worked, isolation
        assertEquals(1, GuidedPlanner.approaches(day, 5).size)
        assertEquals(0, GuidedPlanner.approaches(done(day, 20), 2).size)
    }

    @Test fun restsFitTheApproaches() {
        val s = GuidedPlanner.sequence(day)
        assertEquals(180, GuidedPlanner.rest(done(day, 10), s[0], s[1]))
        assertEquals(150, GuidedPlanner.rest(done(day, 10, 11), s[1], s[2]))
        assertEquals(120, GuidedPlanner.rest(done(day, 20), s[2], s[3]))   // first change: 2 approaches
        assertEquals(120, GuidedPlanner.rest(done(day, 20, 30), s[3], s[4]))
        assertEquals(60, GuidedPlanner.rest(done(day, 20, 30, 21), s[4], s[5])) // second round: plain 60 s
    }

    @Test fun postponeMovesToTheEndAndUnpairs() {
        val r = GuidedPlanner.postpone(done(day, 10, 11), 2)
        assertEquals(listOf(30L, 31), GuidedPlanner.sequence(r).drop(2).take(2).map { it.setId })
        assertEquals(listOf(20L, 21), GuidedPlanner.sequence(r).takeLast(2).map { it.setId })
        assertEquals(30L, GuidedPlanner.next(r)!!.setId)
        assertTrue(GuidedPlanner.sequence(r).none { it.block == 1 && it.superset })
    }

    @Test fun skipKeepsWhatWasDone() {
        val r = GuidedPlanner.skip(done(day, 10, 11, 20), 2)
        assertEquals(1, r.first { it.exercise.id == 2L }.sets.size)
        assertEquals(30L, GuidedPlanner.next(r)!!.setId)
        assertEquals(4, GuidedPlanner.skip(day, 5).size)
    }

    @Test fun lengths() {
        assertEquals(5, GuidedPlanner.sequence(GuidedPlanner.withLength(day, SessionLength.QUICK)).size)
        val long = GuidedPlanner.withLength(day, SessionLength.LONG)
        assertEquals(12, GuidedPlanner.sequence(long).size) // the whole superset grows
        assertEquals(12, GuidedPlanner.sequence(long).map { it.setId }.distinct().size)
        assertTrue(GuidedPlanner.estimateMinutes(GuidedPlanner.withLength(day, SessionLength.QUICK)) < GuidedPlanner.estimateMinutes(day))
    }

    @Test fun finishes() = assertNull(GuidedPlanner.next(done(day, *GuidedPlanner.sequence(day).map { it.setId }.toLongArray())))

    private val coach = LoadCoach("kg", 2.5, 1.0)
    private val lb = LoadCoach("lb", 5.0, 2.2046226)

    @Test fun progression() {
        val r = 6..8
        assertEquals(Advice.FIND, coach.firstSet(r, 1..2, listOf(PastSet(60.0, 0), PastSet(0.0, 8)), 1).advice)
        assertEquals(62.5, coach.firstSet(r, null, listOf(PastSet(60.0, 8), PastSet(60.0, 8)), 3).kg)
        assertEquals(60.0, coach.firstSet(r, null, listOf(PastSet(60.0, 8), PastSet(60.0, 7)), 3).kg)
        assertEquals(57.5, coach.firstSet(r, null, listOf(PastSet(60.0, 5), PastSet(60.0, 5)), 3).kg)
        assertEquals(52.5, coach.firstSet(r, null, listOf(PastSet(60.0, 8), PastSet(60.0, 8)), 20).kg)
        assertEquals(12.5, coach.firstSet(r, null, listOf(PastSet(10.0, 8)), 3).kg)
        assertEquals(55.0, coach.followingSet(r, PastSet(60.0, 4, 0)).kg)
        assertEquals(60.0, coach.followingSet(r, PastSet(60.0, 8, 1)).kg)
        assertEquals(62.5, coach.followingSet(r, PastSet(60.0, 9, 3)).kg)
        assertEquals("30 kg", coach.approachText(60.0, 50))
        val hundred = 100 / 2.2046226
        assertEquals("105 lb", lb.text(lb.firstSet(r, null, listOf(PastSet(hundred, 8)), 3).kg!!))
    }
}
