package dev.ecoplus.integration;

import java.util.Set;

/**
 * DonutSMP profile with optional official read-only API access for Auction House data.
 * /worth, /bal and /baltop outputs are still captured from the normal client chat.
 */
public final class DonutSmpAdapter implements ServerAdapter {
    private static final Set<String> COMMANDS = Set.of(
            "worth", "ah", "auction", "bal", "balance", "baltop"
    );

    @Override
    public String id() {
        return "donutsmp";
    }

    @Override
    public Set<String> knownEconomyCommands() {
        return COMMANDS;
    }

    @Override
    public String limitations() {
        return "Uses the official read-only Auction House API when DONUTSMP_API_KEY is configured. "
                + "/worth, /bal and /baltop are based on visible client responses. "
                + "The official API does not document a /worth endpoint; live base worth prices must be retrieved in game.";
    }
}
