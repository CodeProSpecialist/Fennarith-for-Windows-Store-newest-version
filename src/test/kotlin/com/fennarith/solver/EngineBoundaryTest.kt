package com.fennarith.solver

import com.fennarith.solver.engine.*
import org.junit.Assert.*
import org.junit.Test

class EngineBoundaryTest {
    @Test fun numericBoundaries() {
        assertEquals(1.0, evaluate("mod(2^100,3)"), 0.0)
        assertEquals(2.0, evaluate("mod(-7,3)"), 0.0)
        assertEquals(-2.0, evaluate("mod(7,-3)"), 0.0)
        assertEquals(4503599627370497.0, evaluate("round(4503599627370497)"), 0.0)
        assertTrue(tryEval("ncr(1e20,1)") is EvalResult.Err)
        assertTrue(tryEval("npr(1e20,1)") is EvalResult.Err)
    }

    @Test fun registeredToolsAcceptTheirDocumentedExamples() {
        val failures = mutableListOf<String>()
        for (tool in TOOLS) {
            for (choice in tool.choices.ifEmpty { listOf("") }) {
                try {
                    val inputs = if (tool.id == "calc2app" && choice == "Parametric length") listOf("3*t;4*t", "0", "4") else tool.fields.map { it.initial }
                    val work = tool.compute(inputs, choice)
                    assertTrue(work.result.isNotBlank())
                    assertFalse(work.result.contains("NaN"))
                } catch (e: Throwable) {
                    failures += "${tool.id}/$choice: ${e.message}"
                }
            }
        }
        failures.forEach { println("TOOL FAILURE: $it") }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
