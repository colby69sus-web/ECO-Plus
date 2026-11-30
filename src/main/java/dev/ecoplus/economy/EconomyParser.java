package dev.ecoplus.economy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts numeric candidates from visible server text. Candidates are not
 * automatically treated as verified prices because server formats differ.
 */
public final class EconomyParser {
    private static final Pattern NUMBER = Pattern.compile(
            "(?<![A-Za-z0-9_])([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]+)?|[0-9]+(?:\\.[0-9]+)?)(?![A-Za-z0-9_])"
    );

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
}
