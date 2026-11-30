package com.fennarith.solver

import com.fennarith.solver.engine.*
import org.junit.Assert.*
import org.junit.Test

class CollegeChallengesTest {
    @Test
    fun allCoursesHaveEightHundredDistinctSolvablePrompts() {
        assertEquals(61, COLLEGE_COURSES.map { it.name }.toSet().size)
        val failures = mutableListOf<String>()
        for (course in COLLEGE_COURSES) {
            val prompts = mutableSetOf<String>()
            for (number in 1..COLLEGE_PROBLEMS_PER_COURSE) {
                try {
                    val problem = course.problem(number)
                    assertTrue("duplicate prompt", prompts.add(problem.prompt))
                    val result = problem.solve()
                    assertTrue("missing reasoning", result.lines.isNotEmpty())
                    assertTrue("missing or invalid answer", result.result.isNotBlank() &&
                        listOf("NaN", "undefined", "No root found", "Unable").none { it in result.result })
                } catch (failure: AssertionError) {
                    failures += "${course.name} #$number: ${failure.message}"
                } catch (failure: Exception) {
                    failures += "${course.name} #$number: ${failure.message}"
                }
            }
        }
        assertTrue("${failures.size} failures. First 30:\n${failures.take(30).joinToString("\n")}", failures.isEmpty())
    }

    private fun answer(course: String, number: Int = 1): String =
        COLLEGE_COURSES.single { it.name == course }.problem(number).solve().result

    @Test
    fun independentlyKnownResults() {
        assertEquals("H₁ = ℤ ⊕ ℤ/2, H₂ = 0", answer("Algebraic Topology"))
        assertEquals("4", answer("Graph Theory"))
        assertEquals("4094", answer("Combinatorics"))
        assertEquals("106", answer("Coding Theory"))
        assertEquals("8960", answer("Complex Analysis"))
        assertEquals("3/14", answer("Probability Theory"))
        assertEquals("240", answer("Undergraduate Research"))
        assertEquals("Direct: 1152. Determinant lemma: 1152.", answer("Senior Thesis"))
        assertEquals("3", answer("Introduction to Mathematical Proofs"))
        assertEquals("Maximum 10 at (3, 2)", answer("Linear Programming"))
        assertEquals("0", determinant(listOf(listOf(2,4), listOf(1,2)).map { row -> row.map { it.toBigInteger() } }).toString())
        assertEquals("100891344545564193334812497256", binomialWork("100", "50").result)
        assertEquals("1", modularPowerWork("-3", "100", "11").result)
        assertEquals("-25", integerDeterminantWork("0 2 1\n3 1 0\n1 0 4").result)
        assertEquals("-6", determinant(listOf(listOf(0,2), listOf(3,4)).map { row -> row.map { it.toBigInteger() } }).toString())
    }
}
