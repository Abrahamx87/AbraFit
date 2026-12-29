/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * AbraFit: modified version of LibreFit (https://github.com/LibreFitOrg/LibreFit).
 */

package org.librefit.abrafit.guided

import kotlin.math.roundToInt

/** A set from a past workout or from earlier today. */
data class PastSet(val kg: Double, val reps: Int, val rir: Int? = null)

enum class Advice { FIND, KEEP, UP, DOWN, RETURN }

/** What to lift now and the reason, in one short sentence. */
data class LoadTarget(val kg: Double?, val advice: Advice, val message: String)

/**
 * Double progression with repetitions in reserve. Works in the unit the user sees, so the
 * suggested weights exist on the machine ([step] = 2.5 kg or 5 lb).
 */
class LoadCoach(private val unit: String, private val step: Double, private val toUnit: Double) {

    val unitName: String get() = unit
    val stepKg: Double get() = step / toUnit
    val stepText: String get() = text(stepKg)
    fun fromUnit(value: Double): Double = value / toUnit

    fun round(kg: Double): Double = ((kg * toUnit / step).roundToInt() * step) / toUnit

    private fun up(kg: Double): Double = round(kg * 1.04).let { if (it <= kg + 1e-6) round(kg) + step / toUnit else it }
    private fun down(kg: Double, share: Double): Double =
        round(kg * share).let { if (it >= kg - 1e-6) round(kg) - step / toUnit else it }.coerceAtLeast(step / toUnit)

    fun text(kg: Double): String {
        val value = ((kg * toUnit) * 10).roundToInt() / 10.0
        return (if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()) + " " + unit
    }

    fun approachText(kg: Double, percent: Int): String = text(round(kg * percent / 100.0).coerceAtLeast(step / toUnit))

    /** First set of the exercise today. Sets without weight or reps are not a reference. */
    fun firstSet(range: IntRange, rir: IntRange?, history: List<PastSet>, daysAgo: Long?): LoadTarget {
        val sets = history.filter { it.kg > 0 && it.reps > 0 }
        if (sets.isEmpty()) return LoadTarget(
            null, Advice.FIND,
            "Hoy buscamos tu peso: uno con el que hagas ${range.first} a ${range.last} y sientas que podrías ${reserve(rir)} más."
        )
        val kg = sets.maxOf { it.kg }
        val atTop = sets.filter { it.kg >= kg - 1e-6 }
        val last = "La vez pasada: " + text(kg) + " × " + atTop.joinToString(" y ") { it.reps.toString() } + "."
        return when {
            daysAgo != null && daysAgo >= 14 ->
                LoadTarget(down(kg, 0.88), Advice.RETURN, "$last Llevas $daysAgo días sin hacerlo: hoy vuelve con menos.")

            sets.all { it.reps >= range.last && it.kg >= kg - 1e-6 } ->
                LoadTarget(up(kg), Advice.UP, "$last Llegaste al tope: hoy sube.")

            atTop.first().reps < range.first ->
                LoadTarget(down(kg, 0.95), Advice.DOWN, "$last Quedaste abajo del rango: hoy baja un poco.")

            else -> LoadTarget(kg, Advice.KEEP, "$last Hoy intenta una repetición más.")
        }
    }

    /** Next set of the same exercise, from how the previous one felt a few minutes ago. */
    fun followingSet(range: IntRange, previous: PastSet): LoadTarget {
        if (previous.kg <= 0 || previous.reps <= 0) return LoadTarget(null, Advice.FIND, "Anota tu peso para poder guiarte.")
        val done = "Tu serie anterior: ${text(previous.kg)} × ${previous.reps}."
        return when {
            previous.reps < range.first ->
                LoadTarget(down(previous.kg, 0.93), Advice.DOWN, "$done Baja un poco para quedar en el rango.")

            previous.reps >= range.last && (previous.rir ?: 0) >= 3 ->
                LoadTarget(up(previous.kg), Advice.UP, "$done Te sobró: sube un poco.")

            else -> LoadTarget(previous.kg, Advice.KEEP, "$done Mismo peso.")
        }
    }

    private fun reserve(rir: IntRange?) = when {
        rir == null -> "1 o 2"
        rir.first == 0 -> "casi ninguna"
        else -> "${rir.first} o ${rir.last}"
    }
}
