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
                    val work = tool.compute(tool.fields.map { it.initial }, choice)
                    assertTrue(work.result.isNotBlank())
                    assertFalse(work.result.contains("NaN"))
                } catch (e: Throwable) {
                    failures += "${tool.id}/$choice: ${e.message}"
                }
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
