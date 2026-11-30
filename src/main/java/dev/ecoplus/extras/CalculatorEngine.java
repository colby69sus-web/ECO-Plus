package dev.ecoplus.extras;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Exact, side-effect-free calculator helpers used by ECO+ utility screens. */
public final class CalculatorEngine {
    private CalculatorEngine() {}

    public static BigDecimal add(BigDecimal left, BigDecimal right) {
        return require(left).add(require(right));
    }

    public static BigDecimal subtract(BigDecimal left, BigDecimal right) {
        return require(left).subtract(require(right));
    }

    public static BigDecimal multiply(BigDecimal left, BigDecimal right) {
        return require(left).multiply(require(right));
    }

    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor, int scale) {
        if (scale < 0 || scale > 12) throw new IllegalArgumentException("Scale must be between 0 and 12.");
        BigDecimal safeDivisor = require(divisor);
        if (safeDivisor.signum() == 0) throw new ArithmeticException("Cannot divide by zero.");
        return require(dividend).divide(safeDivisor, scale, RoundingMode.HALF_UP);
    }

    public static BigDecimal stackTotal(BigDecimal pricePerItem, long stacks, int stackSize) {
        if (stacks < 0 || stackSize <= 0) throw new IllegalArgumentException("Invalid stack quantity.");
        return require(pricePerItem).multiply(BigDecimal.valueOf(stacks))
                .multiply(BigDecimal.valueOf(stackSize));
    }

    private static BigDecimal require(BigDecimal value) {
        if (value == null) throw new IllegalArgumentException("A number is required.");
        return value;
    }
}
