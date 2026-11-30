package com.fennarith.solver.engine

import kotlin.math.*

internal val KINDS_U: Map<String, List<Kind>> = mapOf(
    "Operations Research" to listOf(
        k("Economic order quantity", "EOQ = √(2DS/H)") {
            q("D = ${2 * m * m}, S = $a, H = $a. Find EOQ.", "${2 * m}", "√(2·${2 * m * m}·$a/$a) = √${4 * m * m}.")
        },
        k("M/M/1 waiting time", "W = 1/(μ − λ)") {
            q("μ = ${m + a}, λ = $a. Mean time in system?", "1/$m", "1/(${m + a} − $a).")
        },
        k("M/M/1 queue length", "L_q = ρ²/(1 − ρ)") {
            q("There are $m independent M/M/1 queues, each with λ = 1 and μ = 2. Find the total expected queue length.", fr(m, 2), "ρ = 1/2, so L_q = (1/4)/(1/2) = 1/2 each.", "Times $m.")
        },
        k("Expected monetary value", "EMV = Σ p·payoff") {
            q("Win ${100 * m} with p = 1/2, lose ${50 * a} otherwise. EMV?", "${50 * m - 25 * a}", "½·${100 * m} − ½·${50 * a}.")
        },
        k("Critical path", "Longest path through the network") {
            q("Tasks in sequence take $m, $a and $b days; a parallel branch takes ${m + a + b - 1}. Project length?", "${m + a + b}", "Longest path.")
        },
        k("PERT expected time", "(a + 4m + b)/6") {
            q("Optimistic $a, most likely ${a + m}, pessimistic ${a + 2 * m}. Expected time?", "${a + m}", "(${a} + ${4 * (a + m)} + ${a + 2 * m})/6.")
        },
        k("Assignment problem size", "n! possible assignments") {
            q("How many ways to assign ${r % 8 + 2} workers to ${r % 8 + 2} jobs (case $m)?", "${fact(r % 8 + 2)}", "${r % 8 + 2}!.")
        },
        k("Transportation balance", "Supply = demand") {
            q("Supply ${10 * m}, demand ${10 * m + a}. Dummy supply needed?", "$a", "Balance the totals.")
        },
        k("Break-even volume", "Q = F/(p − v)") {
            q("F = ${100 * m}, p = ${a + 5}, v = 5. Break-even Q?", fr(100 * m, a), "${100 * m}/$a.")
        },
        k("Inventory reorder point", "ROP = demand × lead time") {
            q("Daily demand $m, lead time $a days. Reorder point?", "${m * a}", "$m·$a.")
        },
        k("Little's law", "L = λW") {
            q("λ = $m per hour, W = $a hours. Find L.", "${m * a}", "λW.")
        },
        k("Expected value of perfect information", "EVPI = EV with info − EMV") {
            q("EV with perfect info ${m + a}, EMV $m. EVPI?", "$a", "${m + a} − $m.")
        },
        k("Utilization", "ρ = λ/(cμ)") {
            q("λ = $m, c = 2, μ = $m. Utilization?", "1/2", "$m/(2·$m).")
        },
        k("Shortest path", "Add edge weights along the best route") {
            q("Path A–B–C costs $m + $a; direct A–C costs ${m + a + 1}. Shortest?", "${m + a} via B", "Compare the two.")
        },
        k("Knapsack (fractional)", "Take items by value/weight") {
            q("Capacity $m, one item of weight ${2 * m} and value ${2 * a}. Best fractional value?", "$a", "Take half the item.")
        },
        k("Newsvendor critical ratio", "Cu/(Cu + Co)") {
            q("Underage cost $m, overage cost $a. Critical ratio?", fr(m, m + a), "$m/${m + a}.")
        },
        k("Markov chain steady state", "π = πP") {
            q("P(1→2) = 1/$m, P(2→1) = 1/$a. Long-run share of state 2?", fr(a, m + a), "(1/$m)/(1/$m + 1/$a).")
        },
        k("Maximin decision", "Pick the best worst case") {
            q("Option A worst case $m, option B worst case ${m + a}. Maximin choice?", "B", "${m + a} > $m.")
        },
        k("Simple project crashing", "Cost per day saved") {
            q("Crashing saves $a days for ${100 * a * m}. Cost per day?", "${100 * m}", "${100 * a * m}/$a.")
        },
    ),
    "Linear Programming" to listOf(
        k("Corner point evaluation", "Optimum at a vertex") {
            q("Maximize ${m}x + ${a}y on the triangle (0,0), (1,0), (0,1).", "${max(m, a)}", "Check the vertices.")
        },
        k("Feasibility check", "Substitute into each constraint") {
            q("Is ($m, $a) feasible for x + y ≤ ${m + a}, x, y ≥ 0?", "yes", "$m + $a ≤ ${m + a}.")
        },
        k("Slack variable", "s = b − Ax") {
            q("Constraint x + y ≤ ${m + a + 3} at ($m, $a). Slack?", "3", "${m + a + 3} − ${m + a}.")
        },
        k("Intercepts of a constraint", "Set one variable to 0") {
            q("Find the intercepts of ${m}x + ${a}y = ${m * a}.", "($a, 0) and (0, $m)", "x = ${m * a}/$m, y = ${m * a}/$a.")
        },
        k("Dual of a max problem", "max cᵀx s.t. Ax ≤ b ↔ min bᵀy s.t. Aᵀy ≥ c") {
            q("Primal: max ${m}x s.t. x ≤ $a. Write the dual and its optimum.", "min ${a}y s.t. y ≥ $m; optimum ${m * a}", "Strong duality: both ${m * a}.")
        },
        k("Shadow price", "Change in optimum per unit of b") {
            q("max ${m}x s.t. x ≤ b. Shadow price of b?", "$m", "Each extra unit adds $m.")
        },
        k("Simplex ratio test", "Pick the smallest bᵢ/aᵢ") {
            q("Ratios ${m * 2}/2 and ${m * a + a}/$a. Which row leaves?", "the first ($m)", "min($m, ${m + 1}).")
        },
        k("Unbounded LP", "Objective grows without limit") {
            q("max x + y s.t. x − y ≤ $m, x, y ≥ 0. Bounded?", "unbounded", "Increase y freely with x = y.")
        },
        k("Infeasible LP", "Constraints contradict") {
            q("x ≤ $m and x ≥ ${m + a}. Feasible?", "no", "$m < ${m + a}.")
        },
        k("Integer rounding", "LP relaxation bound") {
            q("LP optimum x = ${m}.${a}. Integer bound for maximization?", "≤ ${m}.${a}", "The relaxation bounds the integer optimum.")
        },
        k("Number of basic variables", "= number of constraints") {
            q("Standard form with $m constraints and ${m + a} variables. Basic variables?", "$m", "One per constraint.")
        },
        k("Number of vertices bound", "≤ C(n, m)") {
            q("Upper bound on vertices with ${m + 2} variables and 2 constraints?", "${binomial(m + 2, 2)}", "C(${m + 2}, 2).")
        },
        k("Diet problem cost", "Σ costᵢ·amountᵢ") {
            q("Buy $m units at $$a and $a units at $$m. Total cost?", "$${2 * m * a}", "$m·$a + $a·$m.")
        },
        k("Objective at a point", "z = cᵀx") {
            q("z = ${m}x + ${a}y at (${b}, 1).", "${m * b + a}", "$m·$b + $a.")
        },
        k("Complementary slackness", "yᵢ·sᵢ = 0") {
            q("A constraint has slack $m > 0. Its dual value?", "0", "Complementary slackness.")
        },
        k("Standard form conversion", "Add slack to ≤") {
            q("Convert x + ${m}y ≤ $a to an equation.", "x + ${m}y + s = $a, s ≥ 0", "Add a slack variable.")
        },
        k("Degeneracy", "A basic variable equals 0") {
            q("A basic solution has $a basic variables, one is 0 (case $m). Degenerate?", "yes", "A zero basic variable.")
        },
        k("Sensitivity range", "Allowable increase of c") {
            q("Optimal while c ∈ [$m, ${m + a}]. Allowable increase from $m?", "$a", "${m + a} − $m.")
        },
        k("Two-variable optimum", "Intersection of binding constraints") {
            q("x + y = ${m + a}, x − y = ${m - a}. Find the vertex.", "($m, $a)", "Add and subtract.")
        },
    ),
    "Game Theory" to listOf(
        k("Mixed equilibrium of matching pennies", "p = 1/2") {
            q("Matching pennies with stakes $m. Equilibrium probability of heads?", "1/2", "Indifference.")
        },
        k("Expected payoff", "Σ pᵢqⱼaᵢⱼ") {
            q("Both mix 1/2. Payoffs $m, 0, 0, $a. Expected payoff?", fr(m + a, 4), "(${m} + $a)/4.")
        },
        k("Dominant strategy", "Better in every column") {
            q("Row 1 pays ($m, ${m + a}); row 2 pays (${m - 1}, ${m + a - 1}). Dominant row?", "row 1", "Larger in both columns.")
        },
        k("Prisoner's dilemma equilibrium", "Both defect") {
            q("Temptation ${m + 3}, reward ${m + 2}, punishment ${m + 1}, sucker $m. Equilibrium?", "both defect", "Defect dominates.")
        },
        k("Indifference condition", "Mix to make the opponent indifferent") {
            q("Column payoffs to the opponent: row 1 gives $m, row 2 gives 0 versus 0 and $a. Find p.", fr(a, m + a), "p·$m = (1 − p)$a.")
        },
        k("Value of a zero-sum 2×2 game", "(ad − bc)/(a + d − b − c)") {
            q("Payoffs [[$m, 0],[0, $a]]. Find the value.", fr(m * a, m + a), "${m * a}/${m + a}.")
        },
        k("Saddle point", "Row min = column max") {
            q("[[$m, ${m + a}],[${m - 1}, ${m - 1}]]. Saddle value?", "$m", "Row 1 min $m equals column 1 max $m.")
        },
        k("Backward induction", "Solve the last move first") {
            q("Ultimatum game with $m dollars (whole dollars). Subgame-perfect offer?", "1 dollar (or 0)", "The responder accepts any positive offer.")
        },
        k("Nash bargaining", "Split the surplus equally") {
            q("Surplus ${2 * m}, threat points 0. Each gets?", "$m", "Half each.")
        },
        k("Shapley value (symmetric)", "Equal shares") {
            q("$a symmetric players share ${m * a}. Shapley value each?", "$m", "${m * a}/$a.")
        },
        k("Cournot duopoly", "qᵢ = (a − c)/3") {
            q("Demand P = ${3 * m + 10} − Q, cost 10. Each firm's output?", "$m", "(${3 * m}) / 3.")
        },
        k("Bertrand competition", "Price = marginal cost") {
            q("Identical firms with cost $m. Equilibrium price?", "$m", "Undercutting drives price to cost.")
        },
        k("Repeated game discounting", "Cooperate if δ ≥ (T − R)/(T − P)") {
            q("T = ${m + 2}, R = ${m + 1}, P = $m. Minimum δ?", "1/2", "(1)/(2).")
        },
        k("Number of pure profiles", "Πsᵢ") {
            q("$m players, $a strategies each. Pure profiles?", "${a.toBigInteger().pow(m)}", "$a^$m.")
        },
        k("Best response", "Maximize given the opponent") {
            q("Payoff ${m}x − x² given the opponent. Best response x?", fr(m, 2), "$m − 2x = 0.")
        },
        k("Minimax theorem", "max min = min max") {
            q("max-min is $m in a finite zero-sum game (case $a). Find min-max with mixing.", "$m", "Von Neumann.")
        },
        k("Second-price auction", "Bid your value") {
            q("Your value is ${10 * m}. Optimal bid in a second-price auction?", "${10 * m}", "Truthful bidding.")
        },
        k("Expected revenue (two bidders)", "E[second highest] for U(0,1) = 1/3") {
            q("Two bidders with values U(0, ${3 * m}). Expected price?", "$m", "${3 * m}/3.")
        },
        k("Evolutionary stable mix", "Hawk–dove p = V/C") {
            q("Hawk–dove with V = $a, C = ${m + a}. Hawk share?", fr(a, m + a), "V/C.")
        },
    ),
)
