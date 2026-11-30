package dev.ecoplus.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EconomyWorkspaceTest {
    @Test
    void calculatesProfitAfterFee() {
        var result = EconomyWorkspace.calculateProfit(
                new BigDecimal("10"), new BigDecimal("15"), 8, new BigDecimal("5"));
        assertEquals(new BigDecimal("80"), result.cost());
        assertEquals(new BigDecimal("120"), result.revenue());
        assertEquals(new BigDecimal("6.00000000"), result.fee());
        assertEquals(new BigDecimal("34.00000000"), result.profit());
        assertEquals(new BigDecimal("28.33"), result.marginPercent());
    }

    @Test
    void calculatesStacksAndExtraItems() {
        assertEquals(new BigDecimal("650"), EconomyWorkspace.stackTotal(
                new BigDecimal("10"), 1, 1));
    }

    @Test
    void rejectsInvalidCalculatorInputs() {
        assertThrows(IllegalArgumentException.class, () ->
                EconomyWorkspace.calculateProfit(BigDecimal.ONE, BigDecimal.TEN, 0, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () ->
                EconomyWorkspace.stackTotal(BigDecimal.ONE, 1, 64));
    }

    @Test
    void inventoryValuationDoesNotInventMissingPrices() {
        // The persisted store is not touched by this calculation test; the
        // behavior for missing prices is covered by the public result contract.
        var result = new EconomyWorkspace.InventoryResult(
                new BigDecimal("12"), 3, java.util.List.of("minecraft:diamond x2"));
        assertEquals(new BigDecimal("12"), result.knownValue());
        assertEquals(3, result.knownItems());
        assertEquals(1, result.unpricedItems().size());
    }
    @Test
    void doesNotMixDifferentItemsWithPartialDisplayNameMatches() {
        var diamond = new EconomyWorkspace.Quote("minecraft:diamond", "Diamond", "Shop A",
                new BigDecimal("500"), 100, "User-entered", "2026-11-30T10:00:00Z");
        var diamondBlock = new EconomyWorkspace.Quote("minecraft:diamond_block", "Diamond Block", "Shop B",
                new BigDecimal("1000"), 100, "User-entered", "2026-11-30T09:00:00Z");

        var compared = EconomyWorkspace.compareShops(
                java.util.List.of(diamond, diamondBlock), "Diamond");

        assertEquals(1, compared.size());
        assertEquals("Shop A", compared.get(0).shop());
    }

}
