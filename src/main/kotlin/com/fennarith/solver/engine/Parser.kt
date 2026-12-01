package com.fennarith.solver.engine

private sealed interface Tok {
    data class Num(val v: Double) : Tok
    data class Id(val n: String) : Tok
    data class Op(val op: Char) : Tok
    object LParen : Tok
    object RParen : Tok
    object Comma : Tok
    object Percent : Tok
    object Bang : Tok
}

private val SUPERSCRIPTS = mapOf(
    '⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4',
    '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9',
)

/** Rewrites the friendly symbols a keypad produces into plain ASCII syntax. */
fun normalizeSource(src: String): String {
    val sb = StringBuilder()
    var i = 0
    while (i < src.length) {
        val c = src[i]
        when {
            c == 'π' -> sb.append("pi")
            c == 'θ' -> sb.append("theta")
            c == '×' || c == '·' || c == '∙' -> sb.append('*')
            c == '÷' -> sb.append('/')
            c == '−' || c == '–' || c == '—' -> sb.append('-')
            c == '√' -> sb.append("sqrt ")
            c == '∞' -> sb.append("inf")
            c in SUPERSCRIPTS -> {
                // A run of superscripts is one exponent: x²³ is x^23.
                sb.append('^')
                while (i < src.length && src[i] in SUPERSCRIPTS) {
                    sb.append(SUPERSCRIPTS[src[i]])
                    i++
                }
                continue
            }
            else -> sb.append(c)
        }
        i++
    }
    return barsToAbs(expandFuncPowers(sb.toString()))
}

/** Turns sin^2(x) into (sin(x))^2. */
private fun expandFuncPowers(src: String): String {
    val re = Regex("(sin|cos|tan|sinh|cosh|tanh|log|ln|sqrt|abs)\\s*\\^\\s*([0-9]+)\\s*\\(", RegexOption.IGNORE_CASE)
    val out = StringBuilder()
    var last = 0
    var search = 0
    while (true) {
        val m = re.find(src, search) ?: break
        val open = m.range.last // index of '('
        var depth = 0
        var k = open
        while (k < src.length) {
            if (src[k] == '(') depth++
            else if (src[k] == ')') {
                depth--
                if (depth == 0) { k++; break }
            }
            k++
        }
        if (depth != 0) break
        val inside = src.substring(open + 1, k - 1)
        out.append(src, last, m.range.first).append("(${m.groupValues[1]}($inside))^${m.groupValues[2]}")
        last = k
        search = k
    }
    out.append(src, last, src.length)
    return out.toString()
}

/** Turns |x| into abs(x). */
private fun barsToAbs(src: String): String {
    if (!src.contains('|')) return src
    val sb = StringBuilder()
    var open = false
    for (c in src) {
        if (c != '|') { sb.append(c); continue }
        sb.append(if (open) ")" else "abs(")
        open = !open
    }
    if (open) fail("An absolute-value bar is missing its pair.")
    return sb.toString()
}

/**
 * Splits a run of letters into the longest known names, so that a word like
 * "xy" becomes two variables while "sin", "pi" and "theta" stay whole.
 * Without this, xy would be read as a single unknown variable.
 */
private fun splitIdentifier(word: String): List<Tok> {
    val known = FUNCS + CONSTANTS.keys + setOf("theta", "inf", "ans")
    if (word in known || word.length == 1) return listOf(Tok.Id(word))
    val out = mutableListOf<Tok>()
    var i = 0
    while (i < word.length) {
        // Prefer the longest known name starting here; otherwise take one letter.
        val match = known.filter { word.startsWith(it, i) }.maxByOrNull { it.length }
        if (match != null) { out += Tok.Id(match); i += match.length }
        else { out += Tok.Id(word.substring(i, i + 1)); i++ }
    }
    return out
}

private fun tokenize(src: String): List<Tok> {
    val s = normalizeSource(src)
    val out = mutableListOf<Tok>()
    var i = 0
    while (i < s.length) {
        val c = s[i]
        when {
            c == ' ' || c == '\n' || c == '\t' || c == '\r' -> i++
            c == '(' || c == '[' || c == '{' -> { out += Tok.LParen; i++ }
            c == ')' || c == ']' || c == '}' -> { out += Tok.RParen; i++ }
            c == ',' -> { out += Tok.Comma; i++ }
            c == '%' -> { out += Tok.Percent; i++ }
            c == '!' -> { out += Tok.Bang; i++ }
            BinOp.of(c) != null -> { out += Tok.Op(c); i++ }
            c.isDigit() || c == '.' -> {
                var j = i
                var dots = 0
                while (j < s.length && (s[j].isDigit() || s[j] == '.')) {
                    if (s[j] == '.') { dots++; if (dots > 1) break }
                    j++
                }
                val mantissa = s.substring(i, j)
                if (mantissa == "." || mantissa.toDoubleOrNull() == null) {
                    fail("That decimal is incomplete.")
                }
                var end = j
                // A repeating decimal such as 0.1(6) is a single numeric literal.
                if (dots == 1 && j < s.length && s[j] == '(') {
                    var k = j + 1
                    while (k < s.length && s[k].isDigit()) k++
                    if (k > j + 1 && k < s.length && s[k] == ')') {
                        val decimal = decimalToFraction(s.substring(i, k + 1)).result.split('/')
                        val numerator = decimal[0].toBigInteger()
                        val denominator = decimal.getOrElse(1) { "1" }.toBigInteger()
                        val value = java.math.BigDecimal(numerator).divide(java.math.BigDecimal(denominator), java.math.MathContext.DECIMAL128).toDouble()
                        if (!value.isFinite()) fail("That number is too large to work with.")
                        out += Tok.Num(value)
                        i = k + 1
                        continue
                    }
                }
                // Scientific notation, but only when real digits follow the e.
                if (j < s.length && (s[j] == 'e' || s[j] == 'E')) {
                    var k = j + 1
                    if (k < s.length && (s[k] == '+' || s[k] == '-')) k++
                    val digitsAt = k
                    while (k < s.length && s[k].isDigit()) k++
                    if (k > digitsAt) end = k
                }
                val literal = s.substring(i, end)
                val value = literal.toDoubleOrNull() ?: fail("“$literal” is not a number I can read.")
                if (!value.isFinite()) fail("That number is too large to work with.")
                // A second point straight after a number means something like 3..5.
                if (end < s.length && s[end] == '.') fail("That decimal has too many points.")
                out += Tok.Num(value)
                i = end
            }
            c.isLetter() || c == '_' -> {
                var j = i + 1
                while (j < s.length && (s[j].isLetterOrDigit() || s[j] == '_')) j++
                out += splitIdentifier(s.substring(i, j).lowercase())
                i = j
            }
            else -> fail("I don't know the symbol “$c”.")
        }
    }
    return insertImplicit(out)
}

/** Inserts the multiplication signs people leave out: 2x, 3(x+1), xy. */
private fun insertImplicit(toks: List<Tok>): List<Tok> {
    val out = mutableListOf<Tok>()
    fun ends(t: Tok) = t is Tok.Num || t is Tok.Id || t is Tok.RParen || t is Tok.Percent || t is Tok.Bang
    fun starts(t: Tok) = t is Tok.Num || t is Tok.Id || t is Tok.LParen
    for (i in toks.indices) {
        val a = toks[i]
        out += a
        val b = toks.getOrNull(i + 1) ?: continue
        if (!ends(a) || !starts(b)) continue
        // A function name binds to what follows; it is not a product.
        if (a is Tok.Id && a.n in FUNCS) continue
        out += Tok.Op('*')
    }
    return out
}

private class Parser(private val toks: List<Tok>) {
    private var i = 0

    fun done() = i >= toks.size
    private fun peek(): Tok? = toks.getOrNull(i)
    private fun eat(): Tok = toks.getOrNull(i)?.also { i++ } ?: fail("The expression ends too early.")

    fun parseExpr(): Node {
        var left = parseTerm()
        while (true) {
            val t = peek()
            if (t is Tok.Op && (t.op == '+' || t.op == '-')) {
                eat()
                val op = if (t.op == '+') BinOp.ADD else BinOp.SUB
                left = Node.Bin(op, left, parseTerm())
            } else break
        }
        return left
    }

    private fun parseTerm(): Node {
        var left = parseUnary()
        while (true) {
            val t = peek()
            if (t is Tok.Op && (t.op == '*' || t.op == '/')) {
                eat()
                val op = if (t.op == '*') BinOp.MUL else BinOp.DIV
                left = Node.Bin(op, left, parseUnary())
            } else break
        }
        return left
    }

    private fun parseUnary(): Node {
        val t = peek()
        if (t is Tok.Op && t.op == '-') { eat(); return Node.Neg(parseUnary()) }
        if (t is Tok.Op && t.op == '+') { eat(); return parseUnary() }
        return parsePow()
    }

    /** Powers are right-associative: 2^3^2 is 2^(3^2). */
    private fun parsePow(): Node {
        val left = parsePostfix()
        val t = peek()
        if (t is Tok.Op && t.op == '^') {
            eat()
            return Node.Bin(BinOp.POW, left, parseUnary())
        }
        return left
    }

    private fun parsePostfix(): Node {
        var node = parsePrimary()
        while (true) {
            val t = peek()
            when {
                t is Tok.Percent -> { eat(); node = Node.Bin(BinOp.MUL, node, Node.Num(0.01)) }
                t is Tok.Bang -> { eat(); node = Node.Call("fact", listOf(node)) }
                else -> return node
            }
        }
    }

    private fun parsePrimary(): Node {
        if (done()) fail("The expression ends too early.")
        return when (val t = eat()) {
            is Tok.Num -> Node.Num(t.v)
            is Tok.Id -> parseIdent(t.n)
            is Tok.LParen -> {
                val inner = parseExpr()
                if (done() || peek() !is Tok.RParen) fail("Missing a closing parenthesis.")
                eat()
                inner
            }
            is Tok.Op -> fail("“${t.op}” needs a number or a letter in front of it.")
            is Tok.RParen -> fail("There is a closing parenthesis with nothing to close.")
            is Tok.Comma -> fail("A comma only belongs between a function's inputs.")
            else -> fail("That didn't parse. Check the operators and parentheses.")
        }
    }

    private fun parseIdent(name: String): Node {
        if (name !in FUNCS) return Node.Var(name)
        val next = peek() ?: fail("“$name” needs something to act on, like $name(x).")
        if (next is Tok.LParen) {
            eat()
            val args = mutableListOf<Node>()
            if (peek() !is Tok.RParen) {
                args += parseExpr()
                while (peek() is Tok.Comma) { eat(); args += parseExpr() }
            }
            if (done() || peek() !is Tok.RParen) fail("Missing ) after $name.")
            eat()
            if (args.isEmpty()) fail("$name needs something inside the parentheses.")
            return Node.Call(name, args)
        }
        // Bare form: sqrt 9, sin 30. Binds to one power-expression.
        if (next is Tok.Num || next is Tok.Id) return Node.Call(name, listOf(parsePow()))
        if (next is Tok.Op && next.op == '-') return Node.Call(name, listOf(parseUnary()))
        fail("“$name” needs something to act on, like $name(x).")
    }
}

/** Parses [src] into a tree, or throws [MathError] with a readable reason. */
fun parse(src: String): Node {
    val toks = tokenize(src)
    if (toks.isEmpty()) fail("Write an expression first.")
    val p = Parser(toks)
    val n = p.parseExpr()
    if (!p.done()) fail("There's leftover text. Check the parentheses and operators.")
    return n
}
