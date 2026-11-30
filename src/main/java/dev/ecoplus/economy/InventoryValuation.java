package dev.ecoplus.economy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Values inventory quantities only where a verified unit price is supplied.
 * Unknown items are returned separately and never silently valued at zero.
 */
public record InventoryValuation(
        BigDecimal knownValue,
        long valuedItemCount,
        List<String> unpricedItems
) {
    public InventoryValuation {
        unpricedItems = List.copyOf(unpricedItems);
    }

    public static InventoryValuation calculate(
            Map<String, Long> inventoryQuantities,
            Map<String, BigDecimal> verifiedUnitPrices
    ) {
        if (inventoryQuantities == null || verifiedUnitPrices == null) {
            throw new IllegalArgumentException("Inventory and price maps are required.");
        }

        BigDecimal total = BigDecimal.ZERO;
        long valuedCount = 0;
        List<String> unpriced = new ArrayList<>();

        for (Map.Entry<String, Long> entry : inventoryQuantities.entrySet()) {
            String itemId = entry.getKey();
            Long quantity = entry.getValue();

            if (itemId == null || itemId.isBlank() || quantity == null || quantity < 0) {
                throw new IllegalArgumentException("Inventory contains an invalid item or quantity.");
            }
            if (quantity == 0) {
                continue;
            }

            BigDecimal unitPrice = verifiedUnitPrices.get(itemId);
            if (unitPrice == null) {
                unpriced.add(itemId + " x" + quantity);
                continue;
            }
            if (unitPrice.signum() < 0) {
                throw new IllegalArgumentException("Verified prices cannot be negative.");
            }

            total = total.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));
            valuedCount += quantity;
        }

        return new InventoryValuation(total, valuedCount, unpriced);
    }
}
