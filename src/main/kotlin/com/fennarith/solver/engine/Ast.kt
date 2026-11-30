package com.fennarith.solver.engine

/** Angle mode for trigonometric evaluation. */
enum class Angle { DEG, RAD }

/** A math error the UI can show verbatim to the user. */
class MathError(message: String) : Exception(message)

fun fail(message: String): Nothing = throw MathError(message)

enum class BinOp(val symbol: String) {
    ADD("+"), SUB("-"), MUL("*"), DIV("/"), POW("^");

    val precedence: Int
        get() = when (this) {
            ADD, SUB -> 1
            MUL, DIV -> 2
            POW -> 3
        }

    companion object {
        fun of(c: Char): BinOp? = when (c) {
            '+' -> ADD; '-' -> SUB; '*' -> MUL; '/' -> DIV; '^' -> POW
            else -> null
        }
    }
}

/** Expression tree. */
sealed interface Node {
    data class Num(val v: Double) : Node
    data class Var(val n: String) : Node
    data class Bin(val op: BinOp, val l: Node, val r: Node) : Node
    data class Neg(val a: Node) : Node
    data class Call(val n: String, val args: List<Node>) : Node
}

val ZERO = Node.Num(0.0)
val ONE = Node.Num(1.0)

fun num(v: Double): Node = Node.Num(v)
fun num(v: Int): Node = Node.Num(v.toDouble())

val FUNCS = setOf(
    "sin", "cos", "tan", "sec", "csc", "cot", "asin", "acos", "atan",
    "sinh", "cosh", "tanh", "asinh", "acosh", "atanh", "ncr", "npr", "mod", "root",
    "ln", "log", "log2", "sqrt", "cbrt", "abs", "exp",
    "floor", "ceil", "round", "sign", "fact",
)

/** Functions that accept an optional second argument. */
val VARIADIC = setOf("log")

/** Named constants usable anywhere a variable can appear. */
val CONSTANTS = mapOf(
    "pi" to Math.PI,
    "tau" to Math.PI * 2,
    "e" to Math.E,
    "phi" to (1.0 + Math.sqrt(5.0)) / 2.0,
)

/** True when [n] contains no reference to variable [v]. */
fun freeOf(n: Node, v: String): Boolean = when (n) {
    is Node.Num -> true
    is Node.Var -> n.n != v
    is Node.Neg -> freeOf(n.a, v)
    is Node.Call -> n.args.all { freeOf(it, v) }
    is Node.Bin -> freeOf(n.l, v) && freeOf(n.r, v)
}

/** Every free variable in [n], excluding named constants. */
fun varsOf(n: Node): Set<String> {
    val out = linkedSetOf<String>()
    fun walk(node: Node) {
        when (node) {
            is Node.Num -> Unit
            is Node.Var -> if (node.n !in CONSTANTS) out += node.n
            is Node.Neg -> walk(node.a)
            is Node.Call -> node.args.forEach(::walk)
            is Node.Bin -> { walk(node.l); walk(node.r) }
        }
    }
    walk(n)
    return out
}

/** A worked solution: the heading, the reasoning lines, and the final answer. */
data class Work(
    val title: String,
    val lines: List<String>,
    val result: String,
    val plots: Plots? = null,
)

data class Plots(
    val exprs: List<String>,
    val variable: String,
    val vertical: String,
    val frame: Frame,
) {
    enum class Frame { ROOTS, CURVES }
}
