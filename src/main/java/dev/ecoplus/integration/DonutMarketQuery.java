package dev.ecoplus.integration;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conservative parser for obvious item-market questions.
 * Ambiguous requests are left to the assistant rather than guessed.
 */
public record DonutMarketQuery(String itemSearch, String sort) {
    private static final Pattern PRICE_QUESTION = Pattern.compile(
            "(?i)\\b(?:how much (?:is|are)|what(?:'s| is) (?:the )?(?:price|worth|value) of|(?:price|worth) of|check (?:the )?price of)\\s+(.+?)\\s*[?.!]*$"
    );
    private static final Pattern CHEAPEST_QUESTION = Pattern.compile(
            "(?i)\\b(?:find (?:me )?(?:the )?cheapest(?: listing)?(?: for)?|what(?:'s| is) the cheapest(?: listing)?(?: for)?|cheapest(?: listing)?(?: for)?)\\s*(.*?)\\s*[?.!]*$"
    );
    private static final Pattern BULK_QUESTION = Pattern.compile(
            "(?i)\\b(?:how much (?:would|will|does|is|are)\\s+\\d+\\s+stacks? of|cost of\\s+\\d+\\s+stacks? of)\\s+(.+?)\\s*[?.!]*$"
    );

    public static Optional<DonutMarketQuery> parse(String question) {
        if (question == null || question.isBlank()) {
            return Optional.empty();
        }

        String normalized = question.trim();
        String lower = normalized.toLowerCase(Locale.ROOT);

        if (lower.matches(".*\\b(?:most expensive|highest priced|highest price)\\b.*")) {
            return Optional.of(new DonutMarketQuery("", "highest_price"));
        }

        Matcher bulk = BULK_QUESTION.matcher(normalized);
        if (bulk.find()) {
            String item = cleanItem(bulk.group(1));
            return item.isBlank() ? Optional.empty()
                    : Optional.of(new DonutMarketQuery(item, "lowest_price"));
        }

        Matcher price = PRICE_QUESTION.matcher(normalized);
        if (price.find()) {
            String item = cleanItem(price.group(1));
            return item.isBlank() ? Optional.empty()
                    : Optional.of(new DonutMarketQuery(item, "lowest_price"));
        }

        Matcher cheapest = CHEAPEST_QUESTION.matcher(normalized);
        if (cheapest.find()) {
            return Optional.of(new DonutMarketQuery(cleanItem(cheapest.group(1)), "lowest_price"));
        }

        return Optional.empty();
    }

    private static String cleanItem(String raw) {
        if (raw == null) return "";
        String value = raw.trim()
                .replaceAll("(?i)\\s+(?:on|in)\\s+(?:the\\s+)?(?:ah|auction house|auction)\\s*$", "")
                .replaceAll("(?i)\\s+(?:from|on)\\s+donutsmp\\s*$", "")
                .replaceAll("(?i)\\s+(?:sell for|cost|worth)\\s*$", "")
                .replaceAll("(?i)^(?:the|a|an)\\s+", "")
                .replaceAll("[?.!]+$", "")
                .trim();
        if (value.equalsIgnoreCase("item")
                || value.equalsIgnoreCase("items")
                || value.equalsIgnoreCase("listing")
                || value.equalsIgnoreCase("listings")) {
            return "";
        }
        return value.length() > 80 ? value.substring(0, 80).trim() : value;
    }
}
