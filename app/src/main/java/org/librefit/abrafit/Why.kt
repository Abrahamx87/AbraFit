/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit

import org.librefit.abrafit.guided.GuidedPlanner
import org.librefit.enums.exercise.Mechanic
import org.librefit.ui.models.UiExerciseWithSets

data class Source(val name: String, val url: String)

data class Reason(val title: String, val text: String, val source: Source? = null)

/** The reason behind every choice of the plan, in plain Spanish, with the study it comes from. */
object Why {
    private val ACSM = Source("ACSM 2026, 137 revisiones", "https://pmc.ncbi.nlm.nih.gov/articles/PMC12965823")
    private val ZHANG = Source("Zhang 2025, superseries", "https://doi.org/10.1007/s40279-025-02176-8")
    private val SINGER = Source("Singer 2024, descansos", "https://doi.org/10.3389/fspor.2024.1429789")
    private val REFALO = Source("Refalo 2024, cercanía al fallo", "https://doi.org/10.1080/02640414.2024.2321021")
    private val HERMANN = Source("Without Fail 2025, una serie", "https://pubmed.ncbi.nlm.nih.gov/40249908/")
    private val RIBEIRO = Source("Ribeiro 2020, aproximaciones", "https://pubmed.ncbi.nlm.nih.gov/32971729/")
    private val ENES = Source(
        "Enes 2025, aproximaciones",
        "https://rgu-repository.worktribe.com/output/2989564/warming-up-to-improved-performance-effects-of-different-specific-warm-up-protocols-on-neuromuscular-performance-in-trained-individuals"
    )
    private val NEVES = Source("Neves 2025, recalentar", "https://pmc.ncbi.nlm.nih.gov/articles/PMC12115624/")
    private val ABAD = Source("Abad 2011, calentamiento general", "https://pubmed.ncbi.nlm.nih.gov/21544000/")
    private val KINOSHITA = Source("Kinoshita 2023, pantorrilla", "https://doi.org/10.3389/fphys.2023.1272106")
    private val MAEO = Source("Maeo 2021 y 2023, citados en Kinoshita", "https://doi.org/10.3389/fphys.2023.1272106")
    private val PLOTKIN = Source("Plotkin 2023, hip thrust", "https://doi.org/10.3389/fphys.2023.1279170")

    val generalWarmUp = Reason(
        "Por qué empezar así",
        "Sube la temperatura del músculo. En gente entrenada, sumar calentamiento general al específico mejoró la fuerza máxima en pierna. Ese estudio usó 20 minutos suaves; 5 es lo práctico en el gym, no un número demostrado.",
        ABAD
    )
    val birdDog = Reason(
        "Por qué el bird dog",
        "Prepara el tronco antes de cargar sin doblar ni comprimir la espalda. Es práctica común de entrenadores, no un tratamiento: si la molestia lumbar crece o baja a la pierna, para y ve con un fisio.",
    )
    val approach = Reason(
        "Por qué aproximaciones",
        "Con cargas de 6 repeticiones, subir el peso en dos pasos mejoró el rendimiento frente a calentar muy ligero. En series de 10 casi no hace diferencia, por eso solo las lleva lo pesado o lo que está frío.",
        RIBEIRO
    )

    private val order: Map<String, String> = mapOf(
        "A/Seated_Leg_Curl" to "Va aquí porque la hack casi no trabajó el femoral y necesita su propio ejercicio.",
        "A/Hack_Squat" to "Va primero porque es lo que más energía pide y hoy la prioridad es la pierna.",
        "A/Incline_Dumbbell_Press" to "Va tras la pierna: el pecho sigue fresco, así que rinde completo.",
        "A/Lying_T-Bar_Row" to "Va con el press porque son opuestos: uno empuja y el otro jala.",
        "A/Standing_Calf_Raises" to "Va al final porque es un músculo pequeño y no le quita fuerza a nada.",
        "A/Cable_Rope_Overhead_Triceps_Extension" to "Va después del press. Si fuera antes, el tríceps llegaría cansado y harías menos en pecho.",
        "A/Side_Lateral_Raise" to "Va con el femoral porque no comparten nada: uno descansa mientras el otro trabaja.",
        "B/Incline_Dumbbell_Curl" to "Va después de jalar. Antes, el bíceps cansado te limitaría la espalda.",
        "B/Reverse_Machine_Flyes" to "Va casi al final: es pequeño y ya ayudó en el remo.",
        "B/Machine_Shoulder_Military_Press" to "Va primero para que el hombro llegue fresco al press más pesado del día.",
        "B/Wide-Grip_Lat_Pulldown" to "Va con el press de hombro porque son opuestos: uno empuja hacia arriba y el otro jala hacia abajo.",
        "B/Machine_Hip_Thrust" to "Va después del torso. Como la pierna está fría, lleva sus propias aproximaciones.",
        "B/Butterfly" to "Va aquí porque hoy es el único de pecho y no depende del tríceps, que ya trabajó.",
        "B/Leverage_Iso_Row" to "Va con el pecho porque son opuestos, y completa la espalda que el jalón no cubre.",
        "B/Thigh_Adductor" to "Va al final: es pequeño y no le quita fuerza a lo pesado.",
        "B/Thigh_Abductor" to "Va con el aductor porque son opuestos y suelen estar en la misma máquina o juntos.",
        "C/Incline_Dumbbell_Press" to "Va primero, como en tu viernes: hoy la prioridad es la parte alta del pecho.",
        "C/V-Bar_Pulldown" to "Va con el press porque son opuestos: la espalda trabaja mientras el pecho descansa.",
        "C/Leg_Extensions" to "Va con el femoral: son opuestos y sus máquinas suelen estar juntas.",
        "C/Seated_Leg_Curl" to "Va con el cuádriceps: mientras uno trabaja, el otro descansa.",
        "C/Standing_Low-Pulley_Deltoid_Raise" to "Va después del press, que ya calentó el hombro.",
        "C/One-Arm_Dumbbell_Row" to "Va antes del bíceps, para que el brazo no te limite la espalda.",
        "C/Triceps_Pushdown" to "Va después del press, para no llegar a pecho con el tríceps cansado.",
        "C/Hammer_Curls" to "Va con el tríceps porque son opuestos, y después de jalar.",
        "C/Standing_Calf_Raises" to "Va al final: músculo pequeño que no le quita fuerza a nada.",
    )

    private val choice: Map<String, Reason> = mapOf(
        "Hack_Squat" to Reason("Por qué este ejercicio", "Carga la pierna con toda la espalda apoyada. Sustituye a la prensa, que te molesta en la zona lumbar."),
        "Lying_T-Bar_Row" to Reason("Por qué este ejercicio", "Con el pecho apoyado, la espalda baja no sostiene el peso."),
        "One-Arm_Dumbbell_Row" to Reason("Por qué este ejercicio", "La mano y la rodilla en el banco quitan carga a la espalda baja."),
        "Seated_Leg_Curl" to Reason("Por qué este ejercicio", "Sentado, el femoral trabaja más estirado que acostado y creció más.", MAEO),
        "Cable_Rope_Overhead_Triceps_Extension" to Reason("Por qué este ejercicio", "Con el brazo arriba, el tríceps creció más que empujando hacia abajo.", MAEO),
        "Standing_Calf_Raises" to Reason("Por qué este ejercicio", "De pie creció mucho más que sentado: 12.4 % contra 1.7 % en la parte externa.", KINOSHITA),
        "Machine_Hip_Thrust" to Reason("Por qué este ejercicio", "Con barra, en principiantes hizo crecer el glúteo igual que la sentadilla. La máquina hace el mismo movimiento y es más fácil de cargar, pero ese estudio no la probó.", PLOTKIN),
        "Reverse_Machine_Flyes" to Reason("Por qué este ejercicio", "Trabaja el hombro de atrás. Con el pecho apoyado no puedes ayudarte con la espalda."),
        "Barbell_Hip_Thrust" to Reason("Por qué este ejercicio", "En principiantes hizo crecer el glúteo igual que la sentadilla, sin poner la barra sobre tu espalda.", PLOTKIN),
        "Incline_Dumbbell_Press" to Reason("Por qué este ejercicio", "Da prioridad a la parte alta del pecho, que es la que más cambia cómo te ves."),
        "Side_Lateral_Raise" to Reason("Por qué este ejercicio", "Es el que ensancha el hombro. Lo haces con mancuerna el Día A y en polea el Día C."),
        "Standing_Low-Pulley_Deltoid_Raise" to Reason("Por qué este ejercicio", "Es el que ensancha el hombro. La polea mantiene tensión también abajo."),
        "Leverage_Iso_Row" to Reason("Por qué este ejercicio", "Con el pecho apoyado, la espalda baja no sostiene el peso."),
    )

    /** "A", "B" or "C" for the plan's routines, null for any other. */
    fun day(title: String): String? = Regex("""^Día ([ABC])\b""").find(title)?.groupValues?.get(1)

    fun of(title: String, exercise: UiExerciseWithSets, superset: Boolean): List<Reason> = buildList {
        val id = exercise.exerciseDC.id
        val compound = exercise.exerciseDC.mechanic == Mechanic.COMPOUND
        order["${day(title)}/$id"]?.let {
            add(Reason("Por qué va aquí", "$it Lo que haces al principio es lo que más fuerza gana; para el tamaño, el orden no cambió el resultado.", ACSM))
        }
        choice[id]?.let { add(it) }
        val sets = exercise.sets.size
        add(
            if (sets == 1) Reason("Por qué 1 serie", "Es tu día corto. En gente entrenada, una sola serie por ejercicio dos veces por semana hizo crecer el músculo en 8 semanas.", HERMANN)
            else Reason("Por qué $sets series", "Lo que cuenta es la suma de la semana: 10 o más por músculo dieron más crecimiento. Repartidas en tres días, bastan pocas por ejercicio.", ACSM)
        )
        GuidedPlanner.repRange(exercise)?.let { r ->
            add(
                if (compound) Reason("Por qué ${r.first} a ${r.last} repeticiones", "El músculo crece parecido con cargas ligeras o pesadas. Pesado suma más fuerza, y es el rango que ya dominas.", ACSM)
                else Reason("Por qué ${r.first} a ${r.last} repeticiones", "El músculo crece parecido en muchos rangos. En ejercicios de una articulación, un peso medio se controla mejor.", ACSM)
            )
        }
        GuidedPlanner.rirRange(exercise)?.let {
            add(Reason("Por qué no siempre al fallo", "Parar cuando te quedan 1 o 2 dio el mismo crecimiento que llegar al fallo, con menos cansancio para lo que sigue.", REFALO))
        }
        add(
            if (superset) Reason("Por qué este descanso", "El mismo músculo descansa más de 3 minutos, porque trabaja el otro en medio. Juntar músculos opuestos mantuvo el rendimiento y acortó la sesión.", ZHANG)
            else Reason("Por qué este descanso", "Más de 90 segundos ya no dio más músculo. Aquí es más largo para que rindas en lo pesado.", SINGER)
        )
        if (compound) add(Reason("Por qué aproximar antes", "En pierna, volver a calentar después del torso mejoró el rendimiento. En torso el efecto fue mínimo.", NEVES))
    }

    val sources = listOf(ACSM, ZHANG, SINGER, REFALO, HERMANN, RIBEIRO, ENES, NEVES, ABAD, KINOSHITA, PLOTKIN)
}
