package dev.ecoplus.economy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Normalized item price evidence. A quote is only verified when its source is
 * an official API or a recognized server-visible price response.
 */
public record PriceQuote(
        String itemId,
        BigDecimal totalPrice,
        long itemCount,
        Source source,
        String evidence,
        Instant observedAt
) {
    public enum Source {
        SERVER_RESPONSE,
        OFFICIAL_API,
        AUCTION_HOUSE,
        USER_ENTERED,
        ESTIMATE
    }

    public PriceQuote {
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Item identifier is required.");
        }
        if (totalPrice == null || totalPrice.signum() < 0) {
            throw new IllegalArgumentException("Total price must be zero or positive.");
        }
        if (itemCount <= 0) {
            throw new IllegalArgumentException("Item quantity must be positive.");
        }
        if (source == null) {
            throw new IllegalArgumentException("Quote source is required.");
        }
        evidence = evidence == null ? "" : evidence;
        observedAt = observedAt == null ? Instant.now() : observedAt;
    }

    public BigDecimal unitPrice() {
        return totalPrice.divide(
                BigDecimal.valueOf(itemCount),
                8,
                RoundingMode.HALF_UP
        ).stripTrailingZeros();
    }

    public boolean isVerified() {
        return source == Source.SERVER_RESPONSE
                || source == Source.OFFICIAL_API
                || source == Source.AUCTION_HOUSE;
    }
}
