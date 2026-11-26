package com.fennarith.solver

import com.fennarith.solver.engine.*
import java.io.File
import kotlin.math.abs

/** One checked problem. */
data class Case(
    val id: Int,
    val group: String,
    val problem: String,
    val expected: String,
    val actual: String,
    val ok: Boolean,
    val note: String = "",
)

class Recorder(private val group: String) {
    companion object {
        val all = mutableListOf<Case>()
        private var counter = 0
        fun next() = ++counter
    }

    /** Checks a numeric answer against an expected value. */
    fun num(problem: String, expected: Double, tol: Double = 1e-9, body: () -> Double) {
        val id = next()
        try {
            val v = body()
            val ok = v.isFinite() && abs(v - expected) <= tol * maxOf(1.0, abs(expected))
            all += Case(id, group, problem, fmtExpected(expected), prettyNum(v), ok)
        } catch (e: Exception) {
            all += Case(id, group, problem, fmtExpected(expected), "ERROR: ${e.message}", false)
        }
    }

    /** Checks a text answer for an exact match. */
    fun text(problem: String, expected: String, body: () -> String) {
        val id = next()
        try {
            val v = body().trim()
            all += Case(id, group, problem, expected, v, v == expected)
        } catch (e: Exception) {
            all += Case(id, group, problem, expected, "ERROR: ${e.message}", false)
        }
    }

    /** Checks that a condition holds, describing what was expected. */
    fun check(problem: String, expected: String, body: () -> Pair<Boolean, String>) {
        val id = next()
        try {
            val (ok, actual) = body()
            all += Case(id, group, problem, expected, actual, ok)
        } catch (e: Exception) {
            all += Case(id, group, problem, expected, "ERROR: ${e.message}", false)
        }
    }

    /** Checks that an input is rejected with a readable message. */
    fun rejects(problem: String, body: () -> Any?) {
        val id = next()
        try {
            val v = body()
            all += Case(id, group, problem, "rejected with a message", "accepted: $v", false)
        } catch (e: MathError) {
            val msg = e.message ?: ""
            // A good message explains the problem in plain words rather than
            // leaking a class name or a null.
            val readable = msg.length > 8 && !msg.contains("Exception") && !msg.contains("null")
            all += Case(id, group, problem, "rejected with a message", "rejected: $msg", readable)
        } catch (e: Exception) {
            all += Case(id, group, problem, "rejected with a message", "wrong exception: $e", false)
        }
    }

    private fun fmtExpected(v: Double) = prettyNum(v)
}

object Report {
    fun write() {
        val cases = Recorder.all
        val dir = File("build/mathcheck").apply { mkdirs() }
        val failures = cases.filter { !it.ok }

        File(dir, "report.md").printWriter().use { out ->
            out.println("# Fennarith engine check")
            out.println()
            out.println("${cases.size} problems, ${cases.size - failures.size} passed, ${failures.size} failed.")
            out.println()
            out.println("| group | passed | failed |")
            out.println("|---|---|---|")
            cases.groupBy { it.group }.toSortedMap().forEach { (g, rows) ->
                out.println("| $g | ${rows.count { it.ok }} | ${rows.count { !it.ok }} |")
            }
            if (failures.isNotEmpty()) {
                out.println()
                out.println("## Failures")
                out.println()
                out.println("| # | group | problem | expected | actual |")
                out.println("|---|---|---|---|---|")
                failures.forEach {
                    out.println("| ${it.id} | ${it.group} | `${it.problem}` | ${it.expected} | ${it.actual} |")
                }
            }
            out.println()
            out.println("## All problems")
            out.println()
            out.println("| # | group | problem | expected | actual | ok |")
            out.println("|---|---|---|---|---|---|")
            cases.forEach {
                val p = it.problem.replace("|", "\\|")
                out.println("| ${it.id} | ${it.group} | `$p` | ${it.expected.replace("|", "\\|")} | ${it.actual.replace("|", "\\|")} | ${if (it.ok) "ok" else "FAIL"} |")
            }
        }

        File(dir, "summary.txt").printWriter().use { out ->
            out.println("total=${cases.size} pass=${cases.size - failures.size} fail=${failures.size}")
            failures.forEach { out.println("FAIL #${it.id} [${it.group}] ${it.problem} :: expected ${it.expected} :: got ${it.actual}") }
        }
        println("mathcheck: ${cases.size} problems, ${failures.size} failed -> ${dir.absolutePath}/report.md")
        failures.take(60).forEach { println("FAIL #${it.id} [${it.group}] ${it.problem} | expected ${it.expected} | got ${it.actual}") }
    }
}

/** Numeric derivative, for checking symbolic ones. */
fun numericDeriv(f: (Double) -> Double, x: Double): Double {
    val h = 1e-5 * maxOf(1.0, abs(x))
    return (f(x + h) - f(x - h)) / (2 * h)
}
