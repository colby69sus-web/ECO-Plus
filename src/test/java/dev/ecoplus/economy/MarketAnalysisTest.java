package dev.ecoplus.economy;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MarketAnalysisTest {
    private static PriceQuote quote(
            String item,
            String total,
            long quantity,
            PriceQuote.Source source
    ) {
        return new PriceQuote(
                item,
                new BigDecimal(total),
                quantity,
                source,
                "test evidence",
                Instant.parse("2026-11-30T00:00:00Z")
        );
    }

    @Test
    void calculatesCheapestAverageAndWeightedAverageFromVerifiedListings() {
        var listings = List.of(
                quote("minecraft:emerald", "640", 64, PriceQuote.Source.AUCTION_HOUSE),
                quote("minecraft:emerald", "150", 10, PriceQuote.Source.AUCTION_HOUSE),
                quote("minecraft:emerald", "1000", 64, PriceQuote.Source.AUCTION_HOUSE),
                quote("minecraft:emerald", "1", 1, PriceQuote.Source.USER_ENTERED)
        );

        var analysis = MarketAnalysis.analyze("minecraft:emerald", listings, null).orElseThrow();

        assertEquals("10", analysis.cheapestListing().unitPrice().toPlainString());
        assertEquals(3, analysis.listingCount());
        assertEquals(new BigDecimal("13.54166667"), analysis.averageListingUnitPrice());
        assertEquals(new BigDecimal("12.97101449"), analysis.volumeWeightedUnitPrice());
    }

    @Test
    void comparesCheapestListingAgainstVerifiedWorth() {
        var listings = List.of(
                quote("minecraft:emerald", "320", 64, PriceQuote.Source.AUCTION_HOUSE)
        );
        var worth = quote("minecraft:emerald", "8", 1, PriceQuote.Source.SERVER_RESPONSE);

        var analysis = MarketAnalysis.analyze("minecraft:emerald", listings, worth).orElseThrow();

        assertEquals(new BigDecimal("8"), analysis.worthUnitPrice());
        assertEquals(new BigDecimal("3"), analysis.cheapestListingSpreadAgainstWorth());
    }

    @Test
    void ignoresUnverifiedQuotesAndMismatchedItems() {
        var quotes = List.of(
                quote("minecraft:emerald", "1", 1, PriceQuote.Source.ESTIMATE),
                quote("minecraft:diamond", "1", 1, PriceQuote.Source.AUCTION_HOUSE)
        );

        assertTrue(MarketAnalysis.analyze("minecraft:emerald", quotes, null).isEmpty());
    }
}
