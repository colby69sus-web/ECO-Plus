package dev.ecoplus.economy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void returnsEmptyListForBlankMessages() {
        assertEquals(List.of(), EconomyParser.numberCandidates("   "));
    }
}
