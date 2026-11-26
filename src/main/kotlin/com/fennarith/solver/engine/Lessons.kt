package com.fennarith.solver.engine

data class Lesson(
    val id: String,
    val title: String,
    val track: String,
    val body: List<String>,
    val tryLabel: String,
    val tryInput: String? = null,
    val tryGraph: String? = null,
)

val LESSONS: List<Lesson> = listOf(
    Lesson(
        "balance", "An equation is a balance", "Algebra 1",
        listOf(
            "A letter stands for a number you don't know yet. Writing 2x means two copies of that number multiplied together with 2 — it is not a two-digit numeral.",
            "The equals sign promises both sides weigh the same. You may add, subtract, multiply or divide, but whatever you do must happen to both sides or the promise breaks.",
            "To solve 2x + 3 = 11, take 3 off both sides so the x term stands alone, then divide both sides by 2. Every step peels one operation off x.",
        ),
        "Solve 2x + 3 = 11", "2x+3=11",
    ),
    Lesson(
        "distribute", "Parentheses and like terms", "Algebra 1",
        listOf(
            "3(x + 4) means three copies of the whole sum, so multiply the 3 by each piece: that is the distributive property, a(b + c) = ab + ac.",
            "Like terms share the same variable raised to the same power. 5x and 2x combine into 7x; 5x and 2x² do not, because they are different kinds of term.",
            "Simplify before you balance: expand, collect like terms, then move the numbers one way and the variable terms the other.",
        ),
        "Solve 3(x+4) = 2x+18", "3(x+4)=2x+18",
    ),
    Lesson(
        "slope", "Slope and intercept", "Algebra 1",
        listOf(
            "In y = mx + b, m is the slope — how far y climbs for each step right — and b is where the line crosses the y-axis.",
            "A positive slope rises left to right, a negative one falls, and a slope of zero is flat. Doubling m doubles the steepness.",
            "Two points determine a line: the slope is the change in y divided by the change in x between them.",
        ),
        "Graph y = 2x + 1", tryGraph = "2x+1",
    ),
    Lesson(
        "quadratic", "Quadratics and the formula", "Algebra 2",
        listOf(
            "A quadratic has an x² term. Its graph is a parabola: a single smooth U, opening upward when a is positive and downward when a is negative.",
            "The quadratic formula x = (−b ± √(b² − 4ac)) / (2a) solves every one of them. The fraction bar runs under the whole numerator, covering both the plus and the minus branch.",
            "The discriminant b² − 4ac decides the shape of the answer: positive gives two real roots, zero gives one repeated root where the parabola just touches the axis, and negative gives a conjugate pair of complex roots.",
        ),
        "Solve x² − 5x + 6 = 0", "x^2-5x+6=0",
    ),
    Lesson(
        "factoring", "Factoring", "Algebra 2",
        listOf(
            "Factoring rewrites a sum as a product. It matters because a product is zero only when one of its factors is zero — that turns a quadratic into two easy linear equations.",
            "For x² + bx + c with a leading 1, look for two numbers that multiply to c and add to b.",
            "When the leading coefficient isn't 1, find two numbers multiplying to a·c and adding to b, split the middle term with them, then group in pairs.",
        ),
        "Factor x² − 5x + 6", "x^2-5x+6",
    ),
    Lesson(
        "rational", "Rational equations and extraneous roots", "Algebra 2",
        listOf(
            "To solve an equation with fractions, put both sides over a common denominator. A fraction equals zero exactly when its numerator does, so you can solve the top.",
            "But clearing denominators can invent answers. Any candidate that makes an original denominator zero was never a solution — that value isn't in the domain at all.",
            "So always substitute each answer back into the equation as it was first written. An answer that fails is called extraneous and gets discarded.",
        ),
        "Solve x/(x−2) = 2/(x−2)", "x/(x-2)=2/(x-2)",
    ),
    Lesson(
        "logs", "Logarithms", "College algebra",
        listOf(
            "A logarithm answers the question “what exponent do I need?”. log₁₀(1000) = 3 because 10³ = 1000, and ln is the same question with base e.",
            "Because logs undo exponents, they turn a product into a sum and a power into a product: ln(aᵘ) = u·ln(a). That is what makes exponential equations solvable.",
            "To solve 2^x = 32, take a log of both sides. The exponent comes down in front, leaving x·ln 2 = ln 32, so x = ln 32 / ln 2 = 5.",
        ),
        "Solve 2^x = 32", "2^x=32",
    ),
    Lesson(
        "complexnum", "Complex numbers", "College algebra",
        listOf(
            "The symbol i is defined by i² = −1. Every complex number is a real part plus an imaginary part, a + bi, and you can picture it as a point in the plane.",
            "Adding works coordinate by coordinate. Multiplying uses the distributive property, and the i² term folds back onto the real part with a sign flip.",
            "To divide, multiply top and bottom by the conjugate of the denominator. That makes the bottom c² + d², a plain positive real number.",
        ),
        "Solve x² + 1 = 0", "x^2+1=0",
    ),
    Lesson(
        "limits", "What a limit means", "Calculus 1",
        listOf(
            "A limit asks where a function is heading as x closes in on a point — not what happens at the point itself. The function need not even be defined there.",
            "sin(x)/x is the classic case: at x = 0 it is 0/0, which is meaningless, yet from both sides the values head to 1. So the limit is 1.",
            "The two-sided limit only exists when both sides agree. If the left and right approaches disagree, or either runs off to infinity, there is no single limit.",
        ),
        "Find the limit of sin(x)/x at 0", tryGraph = "sin(x)/x",
    ),
    Lesson(
        "derivative", "The derivative", "Calculus 1",
        listOf(
            "The derivative is the slope of the curve at a point — the limit of the slope of a chord as the two points slide together.",
            "A few rules cover most of it: a power xⁿ becomes n·xⁿ⁻¹, a product uses f′g + fg′, a quotient uses (f′g − fg′)/g², and a composition multiplies by the derivative of the inside, which is the chain rule.",
            "Where the derivative is zero the curve is momentarily flat — those are the candidates for a maximum or a minimum.",
        ),
        "Differentiate x·sin(x)", "x*sin(x)",
    ),
    Lesson(
        "integral", "The integral", "Calculus 1",
        listOf(
            "An antiderivative runs differentiation backwards. Since any constant differentiates to zero, every antiderivative comes with a + C — it is a family of curves, not one.",
            "The power rule reverses to ∫ xⁿ dx = xⁿ⁺¹/(n+1), which works for every n except −1. That one exception is the gap ln|x| fills.",
            "A definite integral measures signed area: area below the axis counts as negative. The fundamental theorem says you get it by evaluating an antiderivative at the two ends and subtracting.",
        ),
        "Integrate x²", "x^2",
    ),
    Lesson(
        "matrices", "Matrices and determinants", "Linear algebra",
        listOf(
            "A matrix is a grid of numbers that acts as a transformation of the plane. Multiplying matrices means composing those transformations, which is why order matters.",
            "The determinant ad − bc is the factor by which area is scaled. A determinant of zero means the transformation flattens the plane onto a line, so information is lost and no inverse exists.",
            "Eigenvalues are the stretch factors along the directions that the transformation leaves pointing the same way. For a 2×2 they solve λ² − (trace)λ + det = 0.",
        ),
        "Eigenvalues of [1 2; 3 4]", null,
    ),
)
