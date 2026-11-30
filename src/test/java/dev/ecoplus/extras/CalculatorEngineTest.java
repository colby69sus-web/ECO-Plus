package dev.ecoplus.extras;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CalculatorEngineTest {
    @Test void calculatesStackTotalsExactly() {
        assertEquals(new BigDecimal("8960000"),
                CalculatorEngine.stackTotal(new BigDecimal("140000"), 1, 64));
    }
    @Test void rejectsDivisionByZero() {
        assertThrows(ArithmeticException.class,
                () -> CalculatorEngine.divide(BigDecimal.ONE, BigDecimal.ZERO, 2));
    }
}
