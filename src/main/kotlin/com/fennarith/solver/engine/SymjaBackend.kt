package com.fennarith.solver.engine

import org.matheclipse.core.eval.ExprEvaluator

/**
 * JVM CAS integration. Only trusted expression-tree nodes are serialized, never
 * raw user commands. No assignment, file operation, or arbitrary CAS program
 * can be entered through this adapter.
 */
internal object SymjaBackend {
    private val evaluators = ThreadLocal.withInitial { ExprEvaluator() }

    private fun expression(n: Node): String = when (n) {
        is Node.Num -> {
            if (!n.v.isFinite()) fail("Nonfinite input.")
            java.math.BigDecimal.valueOf(n.v).stripTrailingZeros().toPlainString().let { value ->
                val d = java.math.BigDecimal(value)
                if (d.scale() <= 0) d.toBigIntegerExact().toString()
                else "(" + d.unscaledValue() + "/10^" + d.scale() + ")"
            }
        }
        is Node.Var -> when (n.n) {
            "pi" -> "Pi"
            "e" -> "E"
            "tau" -> "(2*Pi)"
            "phi" -> "GoldenRatio"
            else -> {
                if (!n.n.matches(Regex("[a-z]"))) fail("Unsupported CAS variable.")
                "fennvar" + n.n
            }
        }
        is Node.Neg -> "(-" + expression(n.a) + ")"
        is Node.Bin -> "(" + expression(n.l) + n.op.symbol + expression(n.r) + ")"
        is Node.Call -> {
            val args = n.args.map(::expression)
            when (n.n) {
                "ln" -> if (args.size == 1) "Log(" + args[0] + ")" else fail("ln takes one argument.")
                "log" -> when (args.size) {
                    1 -> "Log(10," + args[0] + ")"
                    2 -> "Log(" + args[1] + "," + args[0] + ")"
                    else -> fail("log takes one or two arguments.")
                }
                "log2" -> if (args.size == 1) "Log(2," + args[0] + ")" else fail("log2 takes one argument.")
                "sin","cos","tan","sec","csc","cot","sinh","cosh","tanh","sqrt","abs","exp","floor","sign" ->
                    n.n.replaceFirstChar { it.uppercaseChar() } + "(" + args.joinToString(",") + ")"
                "asin","acos","atan" -> ("Arc" + n.n.drop(1).replaceFirstChar { it.uppercaseChar() }) + "(" + args.joinToString(",") + ")"
                "ceil" -> "Ceiling(" + args.joinToString(",") + ")"
                "fact" -> "Factorial(" + args.joinToString(",") + ")"
                else -> fail("This function is not supported by the CAS adapter.")
            }
        }
    }

    /** Polynomial expansion and factorization are algebraically exact for this restricted input. */
    fun polynomial(action: Action, src: String): Work {
        val node = parse(src)
        fun eligible(n: Node): Boolean = when(n) {
            is Node.Num -> n.v.isFinite() && kotlin.math.abs(n.v) <= 1e12
            is Node.Var -> n.n.matches(Regex("[a-z]")) && n.n !in CONSTANTS
            is Node.Neg -> eligible(n.a)
            is Node.Call -> false
            is Node.Bin -> when(n.op) {
                BinOp.DIV -> n.r is Node.Num && n.r.v != 0.0 && eligible(n.l) && eligible(n.r)
                BinOp.POW -> n.r is Node.Num && n.r.v in 0.0..32.0 && n.r.v == kotlin.math.floor(n.r.v) && eligible(n.l)
                else -> eligible(n.l) && eligible(n.r)
            }
        }
        if (!eligible(node) || src.length > 500) fail("This operation needs a supported polynomial with nonnegative integer powers.")
        val operation = if(action == Action.FACTOR) "Factor" else "Expand"
        val raw = evaluators.get().eval(operation + "(" + expression(node) + ")").toString()
        val result = Regex("fennvar([a-z])").replace(raw) { it.groupValues[1] }
        if (!result.matches(Regex("[a-z0-9+*/^(). -]+")) || result.contains("fennvar"))
            fail("The CAS could not return a supported polynomial answer.")
        return Work(if(action == Action.FACTOR) "Factored" else "Expanded",
            listOf("Translate the polynomial into the Symja computer algebra system.",
                "Apply its exact polynomial " + operation.lowercase() + " operation."),
            result)
    }
}
