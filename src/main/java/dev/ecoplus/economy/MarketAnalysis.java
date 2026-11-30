package dev.ecoplus.economy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Deterministic statistics over normalized, verified Auction House listings.
 * It never treats user estimates or unparsed numeric candidates as a price.
 */
public record MarketAnalysis(
        String itemId,
        PriceQuote cheapestListing,
        PriceQuote highestListing,
        int listingCount,
        BigDecimal averageListingUnitPrice,
        BigDecimal volumeWeightedUnitPrice,
        BigDecimal worthUnitPrice,
        BigDecimal cheapestListingSpreadAgainstWorth
) {
    public static Optional<MarketAnalysis> analyze(
            String itemId,
            List<PriceQuote> auctionQuotes,
            PriceQuote worthQuote
    ) {
        if (itemId == null || itemId.isBlank() || auctionQuotes == null) {
            return Optional.empty();
        }

        List<PriceQuote> verified = auctionQuotes.stream()
                .filter(PriceQuote::isVerified)
                .filter(q -> q.source() == PriceQuote.Source.AUCTION_HOUSE)
                .filter(q -> q.itemId().equalsIgnoreCase(itemId))
                .toList();

        if (verified.isEmpty()) {
            return Optional.empty();
        }

        Comparator<PriceQuote> byUnitPrice =
                Comparator.comparing(PriceQuote::unitPrice);
        PriceQuote cheapest = verified.stream().min(byUnitPrice).orElseThrow();
        PriceQuote highest = verified.stream().max(byUnitPrice).orElseThrow();

        BigDecimal sumUnitPrices = verified.stream()
                .map(PriceQuote::unitPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = sumUnitPrices.divide(
                BigDecimal.valueOf(verified.size()),
                8,
                RoundingMode.HALF_UP
        ).stripTrailingZeros();

        BigDecimal totalPrice = verified.stream()
                .map(PriceQuote::totalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalItems = verified.stream()
                .mapToLong(PriceQuote::itemCount)
                .sum();
        BigDecimal weightedAverage = totalPrice.divide(
                BigDecimal.valueOf(totalItems),
                8,
                RoundingMode.HALF_UP
        ).stripTrailingZeros();

        BigDecimal worthUnit = worthQuote != null
                && worthQuote.isVerified()
                && worthQuote.itemId().equalsIgnoreCase(itemId)
                ? worthQuote.unitPrice()
                : null;
        BigDecimal spread = worthUnit == null
                ? null
                : worthUnit.subtract(cheapest.unitPrice());

        return Optional.of(new MarketAnalysis(
                itemId,
                cheapest,
                highest,
                verified.size(),
                average,
                weightedAverage,
                worthUnit,
                spread
        ));
    }
}
