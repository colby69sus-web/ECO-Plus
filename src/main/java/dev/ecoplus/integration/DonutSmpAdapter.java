package dev.ecoplus.integration;

import java.util.Set;

/**
 * DonutSMP profile based on the commands requested by the project owner.
 * It does not assume a private API or a fixed response/menu format.
 */
public final class DonutSmpAdapter implements ServerAdapter {
    private static final Set<String> COMMANDS = Set.of(
            "worth", "ah", "bal", "balance", "baltop"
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
        return "DonutSMP mode recognizes the configured command family only. Prices and listings are available only when the server exposes them to the client.";
    }
}
