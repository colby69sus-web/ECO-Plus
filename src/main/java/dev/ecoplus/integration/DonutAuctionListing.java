package dev.ecoplus.integration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record DonutAuctionListing(
        String itemId,
        String displayName,
        long count,
        BigDecimal totalPrice,
        String seller,
        long timeLeftRaw,
        String variantData,
        List<String> lore
) {
    public DonutAuctionListing {
        variantData = variantData == null ? "" : variantData;
        lore = List.copyOf(lore);
    }

    public BigDecimal unitPrice() {
        return totalPrice.divide(
                BigDecimal.valueOf(count),
                8,
                RoundingMode.HALF_UP
        ).stripTrailingZeros();
    }

    public String variantKey() {
        return itemId + "|" + displayName + "|" + variantData;
    }

    public String evidenceLine() {
        String loreText = lore.isEmpty() ? "" : ", lore: " + String.join(" / ", lore);
        return displayName + " [" + itemId + "] — total $" + totalPrice.toPlainString()
                + " for " + count + ", $" + unitPrice().toPlainString()
                + " per item, seller " + seller + ", raw time_left " + timeLeftRaw
                + loreText;
    }
}
