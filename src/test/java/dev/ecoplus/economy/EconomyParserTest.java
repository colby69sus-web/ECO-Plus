package dev.ecoplus.economy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class EconomyParserTest {
    @Test
    void extractsCandidateNumbersWithoutClaimingTheirMeaning() {
        assertEquals(
                List.of("1250.50", "64"),
                EconomyParser.numberCandidates("Worth: $1,250.50 for 64 items")
        );
    }

    @Test
    void ignoresLettersThatArePartOfIdentifiers() {
        assertEquals(
                List.of("10"),
                EconomyParser.numberCandidates("price10x is 10")
        );
    }

    @Test
    void parsesOnlyStrictSingleLineWorthRows() {
        var one = EconomyParser.parseSimpleWorthLine("Diamond: $1,250.50").orElseThrow();
        assertEquals("Diamond", one.itemName());
        assertEquals(1, one.quantity());
        assertEquals(new BigDecimal("1250.50"), one.totalPrice());

        var stack = EconomyParser.parseSimpleWorthLine("64x Diamond = 8,000 coins").orElseThrow();
        assertEquals("Diamond", stack.itemName());
        assertEquals(64, stack.quantity());
        assertEquals(new BigDecimal("8000"), stack.totalPrice());

        var suffix = EconomyParser.parseSimpleWorthLine("Diamond x64: $8,000").orElseThrow();
        assertEquals(64, suffix.quantity());
        assertEquals(new BigDecimal("8000"), suffix.totalPrice());
    }

    @Test
    void doesNotPromoteAmbiguousServerMessagesToPriceRows() {
        assertTrue(EconomyParser.parseSimpleWorthLine("You have: $1,250").isEmpty());
        assertTrue(EconomyParser.parseSimpleWorthLine("Worth: $1,250 for 64 items").isEmpty());
        assertTrue(EconomyParser.parseSimpleWorthLine("Diamond is probably worth around 1000").isEmpty());
        assertTrue(EconomyParser.parseSimpleWorthLine("Diamond: $1,250\\nEmerald: $500").isEmpty());
    }

    @Test
    void returnsEmptyListForBlankMessages() {
        assertEquals(List.of(), EconomyParser.numberCandidates("   "));
    }
}
