package com.fennarith.solver.engine

import kotlin.math.abs

private fun isZero(n: Node) = n is Node.Num && n.v == 0.0
private fun isOne(n: Node) = n is Node.Num && n.v == 1.0

/** Sort key so that x·2 prints as 2x and variables group together. */
private fun mulRank(n: Node): Int = when {
    n is Node.Num -> 0
    n is Node.Var -> 1
    n is Node.Bin && n.op == BinOp.POW -> 2
    n is Node.Call -> 3
    else -> 4
}

private fun binNum(op: BinOp, l: Double, r: Double): Double? = when (op) {
    BinOp.ADD -> l + r
    BinOp.SUB -> l - r
    BinOp.MUL -> l * r
    BinOp.DIV -> if (r == 0.0) null else l / r
    BinOp.POW -> if (!l.isFinite() || !r.isFinite()) null else try { power(l, r) } catch (e: MathError) { null }
}

/** Folds constants and removes the identities, without reordering a sum. */
fun simplify(n: Node): Node = when (n) {
    is Node.Num, is Node.Var -> n

    is Node.Neg -> when (val a = simplify(n.a)) {
        is Node.Num -> Node.Num(-a.v)
        is Node.Neg -> a.a
        else -> Node.Neg(a)
    }

    is Node.Call -> {
        val args = n.args.map(::simplify)
        when {
            n.n == "ln" && args.size == 1 && args[0].let { it is Node.Var && it.n == "e" } -> ONE
            n.n == "log" && args.size == 1 && args[0].let { it is Node.Num && abs(it.v - 10.0) < 1e-9 } -> ONE
            n.n == "log2" && args.size == 1 && args[0].let { it is Node.Num && abs(it.v - 2.0) < 1e-9 } -> ONE
            n.n == "sqrt" && args.size == 1 && args[0] is Node.Num && (args[0] as Node.Num).v >= 0 -> {
                val root = Math.sqrt((args[0] as Node.Num).v)
                if (root == Math.rint(root)) Node.Num(Math.round(root).toDouble()) else Node.Call(n.n, args)
            }
            args.size == 1 && args[0] is Node.Num && n.n in setOf("abs", "floor", "ceil", "round", "sign", "exp") ->
                try { Node.Num(evalNode(Node.Call(n.n, args))) } catch (e: MathError) { Node.Call(n.n, args) }
            else -> Node.Call(n.n, args)
        }
    }

    is Node.Bin -> simplifyBin(n)
}

private fun simplifyBin(n: Node.Bin): Node {
    val l = simplify(n.l)
    val r = simplify(n.r)

    if (l is Node.Num && r is Node.Num) {
        val v = binNum(n.op, l.v, r.v)
        if (v != null && v.isFinite()) return Node.Num(v)
    }

    when (n.op) {
        BinOp.ADD -> {
            if (isZero(l)) return r
            if (isZero(r)) return l
        }
        BinOp.SUB -> {
            if (isZero(r)) return l
            if (isZero(l)) return simplify(Node.Neg(r))
        }
        BinOp.MUL -> return simplifyProduct(l, r)
        BinOp.DIV -> {
            if (isOne(r)) return l
            if (isZero(l) && !(r is Node.Num && r.v == 0.0)) return ZERO
            // x/x is 1 wherever it is defined at all.
            if (l == r && l !is Node.Num) return ONE
        }
        BinOp.POW -> {
            if (isOne(r)) return l
            if (isZero(r) && !isZero(l)) return ONE
            if (isOne(l)) return ONE
            if (isZero(l) && r is Node.Num && r.v > 0) return ZERO
            // (x^a)^b collapses to x^(ab) for whole exponents.
            if (l is Node.Bin && l.op == BinOp.POW && l.r is Node.Num && r is Node.Num) {
                val e = (l.r as Node.Num).v * r.v
                if (r.v == Math.rint(r.v) && (l.r as Node.Num).v == Math.rint((l.r as Node.Num).v)) return simplify(Node.Bin(BinOp.POW, l.l, Node.Num(e)))
            }
        }
    }
    return Node.Bin(n.op, l, r)
}

/** Flattens a product, folds the numeric factors, and orders what is left. */
private fun simplifyProduct(l: Node, r: Node): Node {
    if (isZero(l) || isZero(r)) return ZERO

    val factors = mutableListOf<Node>()
    fun walk(node: Node) {
        if (node is Node.Bin && node.op == BinOp.MUL) { walk(node.l); walk(node.r) } else factors += node
    }
    walk(l); walk(r)

    var c = 1.0
    val rest = mutableListOf<Node>()
    for (f in factors) {
        if (f is Node.Num) c *= f.v
        else if (f is Node.Neg) { c = -c; rest += f.a }
        else rest += f
    }
    if (c == 0.0) return ZERO
    if (rest.isEmpty()) return Node.Num(c)

    rest.sortBy(::mulRank)

    // Fold a lone numeric fraction so 2·(3/x) prints as 6/x.
    val only = rest.singleOrNull()
    if (only is Node.Bin && only.op == BinOp.DIV && only.l is Node.Num) {
        return Node.Bin(BinOp.DIV, Node.Num(c * (only.l as Node.Num).v), only.r)
    }

    var body = rest[0]
    for (f in rest.drop(1)) body = Node.Bin(BinOp.MUL, body, f)
    return when {
        c == 1.0 -> body
        c == -1.0 -> Node.Neg(body)
        else -> Node.Bin(BinOp.MUL, Node.Num(c), body)
    }
}

// ---------------------------------------------------------------------------
// Term collection: turns a polynomial-shaped tree into like terms and back.
// ---------------------------------------------------------------------------

/** One monomial: a coefficient and the exponent of each variable. */
data class Term(val coef: Double, val exp: Map<String, Double>)

private fun termKey(exp: Map<String, Double>): String =
    exp.entries.filter { abs(it.value) > 1e-9 }
        .sortedBy { it.key }
        .joinToString("*") { "${it.key}^${it.value}" }

private fun addExp(a: Map<String, Double>, b: Map<String, Double>): Map<String, Double> {
    val out = LinkedHashMap(a)
    for ((k, v) in b) out[k] = (out[k] ?: 0.0) + v
    return out
}

private fun mergeTerms(terms: List<Term>): List<Term> {
    val map = LinkedHashMap<String, Term>()
    for (t in terms) {
        val coef = t.coef
        if (coef == 0.0) continue
        val key = termKey(t.exp)
        val prev = map[key]
        map[key] = if (prev == null) Term(coef, t.exp) else prev.copy(coef = prev.coef + coef)
    }
    return map.values.filter { it.coef != 0.0 }
}

/** Expands [n] into like terms, or null when it is not a polynomial shape. */
fun collectTerms(n: Node): List<Term>? = when (n) {
    is Node.Num -> listOf(Term(n.v, emptyMap()))
    is Node.Var -> CONSTANTS[n.n]
        ?.let { listOf(Term(it, emptyMap())) }
        ?: listOf(Term(1.0, mapOf(n.n to 1.0)))

    is Node.Neg -> collectTerms(n.a)?.map { Term(-it.coef, it.exp) }
    is Node.Call -> null

    is Node.Bin -> when (n.op) {
        BinOp.ADD -> {
            val l = collectTerms(n.l); val r = collectTerms(n.r)
            if (l != null && r != null) mergeTerms(l + r) else null
        }
        BinOp.SUB -> {
            val l = collectTerms(n.l); val r = collectTerms(n.r)
            if (l != null && r != null) mergeTerms(l + r.map { Term(-it.coef, it.exp) }) else null
        }
        BinOp.MUL -> {
            val l = collectTerms(n.l); val r = collectTerms(n.r)
            if (l == null || r == null) null
            else mergeTerms(l.flatMap { a -> r.map { b -> Term(a.coef * b.coef, addExp(a.exp, b.exp)) } })
        }
        BinOp.DIV -> {
            val d = simplify(n.r)
            if (d is Node.Num && d.v != 0.0) {
                collectTerms(n.l)?.let { terms -> mergeTerms(terms.map { Term(it.coef / d.v, it.exp) }) }
            } else null
        }
        BinOp.POW -> {
            val e = simplify(n.r)
            if (e !is Node.Num || e.v != Math.rint(e.v) || e.v < 0 || e.v > 8) null
            else {
                val k = Math.round(e.v).toInt()
                val base = collectTerms(n.l)
                if (base == null) null
                else {
                    var acc = listOf(Term(1.0, emptyMap()))
                    repeat(k) {
                        acc = mergeTerms(acc.flatMap { a -> base.map { b -> Term(a.coef * b.coef, addExp(a.exp, b.exp)) } })
                    }
                    acc
                }
            }
        }
    }
}

private fun termNode(t: Term, forceAbs: Boolean = false): Node {
    val coef = if (forceAbs) abs(t.coef) else t.coef
    val vars = t.exp.entries.filter { abs(it.value) > 1e-9 }.sortedBy { it.key }
    val unit = abs(coef) == 1.0
    if (!forceAbs && coef < 0 && vars.isNotEmpty()) return Node.Neg(termNode(Term(-coef, t.exp)))

    var body: Node? = if (vars.isNotEmpty() && unit) null else Node.Num(abs(coef).let { if (forceAbs || coef > 0) it else -it })
    for ((name, exp) in vars) {
        val atom: Node = if (abs(exp - 1.0) < 1e-9) Node.Var(name)
        else Node.Bin(BinOp.POW, Node.Var(name), Node.Num(exp))
        body = if (body == null) atom else Node.Bin(BinOp.MUL, body, atom)
    }
    return body ?: Node.Num(coef)
}

/** Rebuilds a tree from like terms, highest degree first. */
fun fromTerms(terms: List<Term>): Node {
    if (terms.isEmpty()) return ZERO
    fun degree(t: Term) = t.exp.values.sum()
    var sorted = terms.sortedWith(
        compareByDescending<Term> { degree(it) }.thenBy { termKey(it.exp) }
    )
    // Lead with a positive term when there is one, so we don't open with a minus.
    if (sorted[0].coef < 0 && sorted.any { it.coef > 0 }) {
        val i = sorted.indexOfFirst { it.coef > 0 }
        sorted = listOf(sorted[i]) + sorted.filterIndexed { idx, _ -> idx != i }
    }
    var acc = termNode(sorted[0])
    for (t in sorted.drop(1)) {
        acc = if (t.coef < 0) Node.Bin(BinOp.SUB, acc, termNode(t, forceAbs = true))
        else Node.Bin(BinOp.ADD, acc, termNode(t))
    }
    return acc
}

/** Collects like terms everywhere it can, leaving the rest untouched. */
fun canonical(n: Node): Node = when (n) {
    is Node.Num, is Node.Var -> n
    is Node.Neg -> {
        val inner = canonical(n.a)
        collectTerms(Node.Neg(inner))?.let(::fromTerms) ?: Node.Neg(inner)
    }
    is Node.Call -> Node.Call(n.n, n.args.map(::canonical))
    is Node.Bin -> {
        val node = Node.Bin(n.op, canonical(n.l), canonical(n.r))
        collectTerms(node)?.let(::fromTerms) ?: node
    }
}
