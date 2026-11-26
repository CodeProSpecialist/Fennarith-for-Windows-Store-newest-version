package com.fennarith.solver.engine

import java.math.BigDecimal

/** Square root with Double precision and the exponent range of BigDecimal. */
internal fun sqrtDecimal(value: BigDecimal): BigDecimal {
    if (value.signum() == 0) return BigDecimal.ZERO
    val exponent = value.precision() - value.scale() - 1
    val halfExponent = Math.floorDiv(exponent, 2)
    val mantissa = value.scaleByPowerOfTen(-2 * halfExponent)
    return BigDecimal.valueOf(Math.sqrt(mantissa.toDouble())).scaleByPowerOfTen(halfExponent)
}
