package dev.ecoplus.integration;

import java.util.Set;

/**
 * DonutSMP profile with optional official read-only API access.
 * /worth is still derived from a visible client command response.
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
        return "Uses official read-only Auction House, player stats and money leaderboard API endpoints "
                + "when DONUTSMP_API_KEY is configured. /worth is based on visible client responses; "
                + "the official API does not document a /worth endpoint.";
    }
}
