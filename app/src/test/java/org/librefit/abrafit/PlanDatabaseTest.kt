package org.librefit.abrafit

import android.app.Application
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.runner.RunWith
import org.librefit.abrafit.guided.GuidedPlanner
import org.librefit.abrafit.guided.SessionLength
import org.librefit.db.AppDatabase
import org.librefit.db.entity.*
import org.librefit.db.entity.Set
import org.librefit.db.relations.*
import org.librefit.db.repository.*
import org.librefit.enums.WorkoutState
import org.librefit.models.Weight
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.*
import org.librefit.ui.models.mappers.toUi

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PlanDatabaseTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun oldDataSurvivesTheNewColumn() {
        helper.createDatabase("m.db", 5).apply {
            execSQL("INSERT INTO workouts (id,routineId,notes,title,state,timeElapsed,position,created,completed) VALUES (1,7,'','Día A · Full Body','COMPLETED',60,0,'2026-12-29T10:00','2026-12-29T11:00')")
            close()
        }
        val db = helper.runMigrationsAndValidate("m.db", 6, true, AppDatabase.MIGRATION_2_3)
        db.query("SELECT title FROM workouts").use { assertTrue(it.moveToFirst()); assertEquals("Día A · Full Body", it.getString(0)) }
        db.query("SELECT rir FROM sets").close()
    }

    @Test fun updateKeepsHistoryRotationAndLoads() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val json = Json { ignoreUnknownKeys = true }
        val catalog = json.decodeFromString<List<ExerciseDC>>(File("src/main/res/raw/exercises.json").readText()).map(SpanishGuides::apply)
        db.getDatasetDao().setDataset(catalog)
        val repo = WorkoutRepository(db.getWorkoutDao())
        val dataset = mockk<DatasetRepository>(); every { dataset.dataset } returns MutableStateFlow(catalog.map { it.toUi() })
        val id = repo.addWorkoutWithExercisesAndSets(WorkoutWithExercisesAndSets(
            Workout(id = 0, routineId = 77, title = "Día A · Full Body", state = WorkoutState.ROUTINE),
            listOf(ExerciseWithSets(Exercise(idExerciseDC = "Hack_Squat"), listOf(Set(load = Weight.kilograms(80.0)), Set())))
        ))
        repo.addWorkoutWithExercisesAndSets(WorkoutWithExercisesAndSets(
            Workout(id = 0, routineId = 77, title = "Día A · Full Body", state = WorkoutState.COMPLETED),
            listOf(ExerciseWithSets(Exercise(idExerciseDC = "Hack_Squat"), listOf(Set(load = Weight.kilograms(80.0), reps = 8, completed = true, rir = 2))))
        ))
        AbraFitSeeder.upgradePlan(repo, dataset)
        val routines = repo.routines.first()
        assertEquals(listOf(id), routines.map { it.id }); assertEquals(77L, routines[0].routineId)
        val day = repo.getWorkoutWithExercisesAndSets(id)
        assertEquals(7, day.exercisesWithSets.size)
        assertEquals(listOf(80.0, 80.0), day.exercisesWithSets.first { it.exerciseDC.id == "Hack_Squat" }.sets.map { it.load.inKilograms })
        assertEquals(2, repo.getCompletedWorkoutsWithExercisesAndSetsFromRoutine(77)[0].exercisesWithSets[0].sets[0].rir)
        // The other two days, and the numbers the app shows
        AbraFitSeeder.seedPlan(AbraFitSeeder.Plan.FULL_BODY_ABC, true, repo, dataset)
        repo.routines.first().filter { it.id != id }.forEach { r ->
            val e = repo.getWorkoutWithExercisesAndSets(r.id).exercisesWithSets
            println("PLAN ${r.title}: " + SessionLength.entries.joinToString { l -> GuidedPlanner.withLength(e, l).let { x -> "$l ${x.sumOf { it.sets.size }} series ${GuidedPlanner.estimateMinutes(x)} min" } })
            GuidedPlanner.blocks(e).forEach { b -> println("   " + b.joinToString(" + ") { it.exerciseDC.name + " ×" + it.sets.size + " aprox" + GuidedPlanner.approaches(e, it.exercise.id).size }) }
        }
    }

    /** Every exercise of his PDF is in the week, and nothing else; each one has guide, photos and reason. */
    @Test fun onlyHisExercises() {
        val his = kotlin.collections.setOf("Incline_Dumbbell_Press", "Machine_Shoulder_Military_Press", "Butterfly", "Standing_Low-Pulley_Deltoid_Raise",
            "Cable_Rope_Overhead_Triceps_Extension", "Triceps_Pushdown", "Wide-Grip_Lat_Pulldown", "Lying_T-Bar_Row", "Leverage_Iso_Row",
            "Reverse_Machine_Flyes", "Incline_Dumbbell_Curl", "Hammer_Curls", "Seated_Leg_Curl", "Hack_Squat", "Leg_Extensions",
            "Thigh_Adductor", "Thigh_Abductor", "Standing_Calf_Raises", "Machine_Hip_Thrust", "V-Bar_Pulldown", "Side_Lateral_Raise", "One-Arm_Dumbbell_Row")
        val catalog = Json { ignoreUnknownKeys = true }.decodeFromString<List<ExerciseDC>>(File("src/main/res/raw/exercises.json").readText()).map(SpanishGuides::apply).associateBy { it.id }
        val days = (0..2).map { d -> AbraFitSeeder.demo(d, catalog.keys).map { it.exercise.idExerciseDC } }
        assertEquals(his, days.flatten().toSet())
        days.forEachIndexed { d, ids -> ids.forEach { id ->
            assertNotNull(SpanishGuides.name(id), id)
            val ui = org.librefit.ui.models.UiExerciseWithSets(exerciseDC = catalog.getValue(id).toUi())
            assertTrue(Why.of("Día ${"ABC"[d]} · Full Body", ui, false).any { it.title == "Por qué va aquí" }, "$d $id")
        } }
        SpanishGuides.alternatives.values.flatten().forEach { assertTrue(it in catalog, it); assertNotNull(SpanishGuides.name(it), it) }
    }
}
