package dev.ecoplus.economy;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class EconomyMath {
    private EconomyMath() {
    }

    public static BigDecimal total(BigDecimal unitPrice, long quantity) {
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Unit price must be zero or positive.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity must be zero or positive.");
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public static BigDecimal average(BigDecimal total, long quantity) {
        if (total == null || total.signum() < 0 || quantity <= 0) {
            throw new IllegalArgumentException("A positive quantity and non-negative total are required.");
        }
        return total.divide(BigDecimal.valueOf(quantity), 8, RoundingMode.HALF_UP)
                .stripTrailingZeros();
    }

    public static BigDecimal difference(BigDecimal sellTotal, BigDecimal buyTotal) {
        if (sellTotal == null || buyTotal == null) {
            throw new IllegalArgumentException("Both totals are required.");
        }
        return sellTotal.subtract(buyTotal);
    }
}
