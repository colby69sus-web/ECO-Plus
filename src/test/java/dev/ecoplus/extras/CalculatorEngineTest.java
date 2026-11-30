package dev.ecoplus.extras;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CalculatorEngineTest {
    @Test void calculatesStackTotalsExactly() {
        assertEquals(new BigDecimal("8960000"),
                CalculatorEngine.stackTotal(new BigDecimal("140000"), 1, 64));
    }
    @Test void supportsExactAdditionAndSubtraction() {
        assertEquals(new BigDecimal("12.75"),
                CalculatorEngine.add(new BigDecimal("10.25"), new BigDecimal("2.50")));
        assertEquals(new BigDecimal("7.75"),
                CalculatorEngine.subtract(new BigDecimal("10.25"), new BigDecimal("2.50")));
    }

    @Test void dividesWithConfiguredScale() {
        assertEquals(new BigDecimal("0.33333333"),
                CalculatorEngine.divide(BigDecimal.ONE, new BigDecimal("3"), 8));
    }

    @Test void rejectsDivisionByZero() {
        assertThrows(ArithmeticException.class,
                () -> CalculatorEngine.divide(BigDecimal.ONE, BigDecimal.ZERO, 2));
    }
}
