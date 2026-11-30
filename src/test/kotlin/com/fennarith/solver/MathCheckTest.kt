package com.fennarith.solver

import org.junit.Test
import org.junit.Assert.fail

/**
 * Runs every checked problem in one pass and writes a report, so a single
 * run shows every failure rather than stopping at the first.
 */
class MathCheckTest {
    @Test
    fun everyProblem() {
        T1Arithmetic.run()
        T2Equations.run()
        T3Calculus.run()
        T4Tools.run()
        T5Format.run()
        T6Graphs.run()
        T7Thousand.run()
        T8CalcTwo.run()
        Report.write()

        val cases = Recorder.all
        val failures = cases.filter { !it.ok }
        if (cases.size < 500) fail("Only ${cases.size} problems were checked; the suite should cover at least 500.")
        if (failures.isNotEmpty()) {
            fail("${failures.size} of ${cases.size} problems failed. See build/mathcheck/report.md")
        }
    }
}
