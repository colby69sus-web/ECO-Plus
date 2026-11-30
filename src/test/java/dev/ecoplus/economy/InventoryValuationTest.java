package dev.ecoplus.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InventoryValuationTest {
    @Test
    void valuesOnlyItemsWithVerifiedPricesAndListsUnknownItems() {
        Map<String, Long> inventory = new LinkedHashMap<>();
        inventory.put("minecraft:emerald", 128L);
        inventory.put("minecraft:diamond", 12L);

        Map<String, BigDecimal> prices = Map.of(
                "minecraft:emerald", new BigDecimal("15.5")
        );

        InventoryValuation result = InventoryValuation.calculate(inventory, prices);

        assertEquals(new BigDecimal("1984.0"), result.knownValue());
        assertEquals(128L, result.valuedItemCount());
        assertEquals(1, result.unpricedItems().size());
        assertEquals("minecraft:diamond x12", result.unpricedItems().get(0));
    }
}
