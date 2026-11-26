package com.fennarith.solver.engine

import kotlin.math.atan2
import kotlin.math.sqrt

/** Solves a triangle from three side lengths. Angles are opposite a, b and c. */
fun triangleSSS(a: Double, b: Double, c: Double): Work {
    val sides = listOf(a, b, c)
    if (sides.any { !it.isFinite() || it <= 0.0 }) fail("Enter three positive finite side lengths.")
    val (longest, middle, shortest) = sides.sortedDescending()
    val gap = longest - middle
    if (shortest <= gap) fail("The two shorter sides must add up to more than the longest side.")

    // Kahan's rearrangement of Heron's formula retains the small difference
    // between the long sides when the triangle is nearly degenerate.
    val y = middle / longest
    val z = shortest / longest
    val heightFactor = sqrt(1 + (y + z)) * sqrt((shortest - gap) / longest) *
        sqrt(z + gap / longest) * sqrt(1 + (middle - shortest) / longest)
    val area = (heightFactor * (longest / 4)) * longest
    val perimeter = sides.sum()
    val angles = sides.indices.map { i ->
        val p = sides[i] / longest
        val adjacent1 = sides[(i + 1) % 3]
        val adjacent2 = sides[(i + 2) % 3]
        val q = maxOf(adjacent1, adjacent2)
        val r = minOf(adjacent1, adjacent2) / longest
        // atan2(4 × scaled area, 2bc cos A) also works for obtuse angles.
        Math.toDegrees(atan2(heightFactor, ((q - sides[i]) / longest) * (q / longest + p) + r * r))
    }
    if (!area.isFinite() || area == 0.0 || !perimeter.isFinite()) fail("The area or perimeter is outside numeric range.")
    fun show(value: Double) = prettyNum(value, snapTiny = false)
    return Work(
        "Triangle from three sides",
        listOf(
            "A, B and C are opposite sides a, b and c, respectively.",
            "Add the side lengths for the perimeter.",
            "Use Heron’s formula for area. Recover each angle from its sine and cosine using the area and the law of cosines.",
        ),
        "Area = ${show(area)} · Perimeter = ${show(perimeter)}\n" +
            "A = ${show(angles[0])}° · B = ${show(angles[1])}° · C = ${show(angles[2])}°",
    )
}
