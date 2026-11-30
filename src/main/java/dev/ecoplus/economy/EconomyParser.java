package dev.ecoplus.economy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conservative parser for visible economy text. Numeric tokens are merely
 * candidates; only a user-confirmed candidate may enter the price database.
 */
public final class EconomyParser {
    private static final Pattern NUMBER = Pattern.compile(
            "(?<![A-Za-z0-9_])([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]+)?|[0-9]+(?:\\.[0-9]+)?)(?![A-Za-z0-9_])"
    );
    private static final Pattern SIMPLE_WORTH_LINE = Pattern.compile(
            "^\\s*(?:(\\d{1,6})\\s*[x×]\\s*)?"
                    + "([A-Za-z][A-Za-z0-9 _'-]{0,48}?)"
                    + "(?:\\s*[x×]\\s*(\\d{1,6}))?"
                    + "\\s*(?::|=|[-–])\\s*(?:\\$|coins?\\s*)?"
                    + "([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)(?:\\.([0-9]+))?"
                    + "\\s*(?:coins?|dollars?)?\\s*$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Set<String> GENERIC_LABELS = Set.of(
            "total", "worth", "price", "value", "balance", "money",
            "you have", "items", "item", "inventory", "your inventory"
    );

    public record PotentialPrice(String itemName, long quantity, BigDecimal totalPrice) {
        public PotentialPrice {
            if (itemName == null || itemName.isBlank() || quantity <= 0
                    || totalPrice == null || totalPrice.signum() < 0) {
                throw new IllegalArgumentException("Invalid potential price candidate.");
            }
        }
    }

    private EconomyParser() {
    }

    public static List<String> numberCandidates(String message) {
        if (message == null || message.isBlank()) {
            return List.of();
        }

        List<String> candidates = new ArrayList<>();
        Matcher matcher = NUMBER.matcher(message);
        while (matcher.find() && candidates.size() < 12) {
            String value = matcher.group(1).replace(",", "");
            try {
                new BigDecimal(value);
                candidates.add(value);
            } catch (NumberFormatException ignored) {
                // Keep scanning if a locale-specific token is not a decimal.
            }
        }
        return List.copyOf(candidates);
    }

    /**
     * Recognizes only one complete, simple item-price row. Ambiguous multi-line
     * or prose output is intentionally not interpreted as a price.
     */
    public static Optional<PotentialPrice> parseSimpleWorthLine(String message) {
        if (message == null || message.isBlank() || message.length() > 180) {
            return Optional.empty();
        }
        String normalized = message.replaceAll("(?i)§[0-9A-FK-ORX]", "").trim();
        Matcher matcher = SIMPLE_WORTH_LINE.matcher(normalized);
        if (!matcher.matches()) return Optional.empty();

        String itemName = matcher.group(2).trim().replaceAll("\\s+", " ");
        String label = itemName.toLowerCase(Locale.ROOT);
        if (itemName.length() > 48 || GENERIC_LABELS.contains(label)
                || itemName.matches(".*\\d.*")) {
            return Optional.empty();
        }

        try {
            long prefixCount = matcher.group(1) == null ? 1 : Long.parseLong(matcher.group(1));
            long suffixCount = matcher.group(3) == null ? 1 : Long.parseLong(matcher.group(3));
            if (prefixCount != 1 && suffixCount != 1) return Optional.empty();
            long quantity = prefixCount == 1 ? suffixCount : prefixCount;
            if (quantity <= 0 || quantity > 1_000_000) return Optional.empty();

            String decimalText = matcher.group(4).replace(",", "")
                    + (matcher.group(5) == null ? "" : "." + matcher.group(5));
            BigDecimal total = new BigDecimal(decimalText);
            if (total.signum() < 0) return Optional.empty();
            return Optional.of(new PotentialPrice(itemName, quantity, total));
        } catch (RuntimeException ignored) {
            return Optional.empty();
        }
    }
}
