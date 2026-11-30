package dev.ecoplus.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EconomyMathTest {
    @Test
    void calculatesBulkTotalExactly() {
        assertEquals(
                new BigDecimal("160000"),
                EconomyMath.total(new BigDecimal("2500"), 64)
        );
    }

    @Test
    void calculatesAverageWithControlledScale() {
        assertEquals(
                new BigDecimal("12.5"),
                EconomyMath.average(new BigDecimal("50"), 4)
        );
    }

    @Test
    void calculatesProfitDifferenceWithoutFloatingPoint() {
        assertEquals(
                new BigDecimal("25.75"),
                EconomyMath.difference(new BigDecimal("100.75"), new BigDecimal("75.00"))
        );
    }

    @Test
    void rejectsNegativeQuantityAndPrice() {
        assertThrows(
                IllegalArgumentException.class,
                () -> EconomyMath.total(new BigDecimal("-1"), 10)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> EconomyMath.total(BigDecimal.ONE, -10)
        );
    }
}
