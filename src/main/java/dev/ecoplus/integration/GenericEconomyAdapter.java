package dev.ecoplus.integration;

import java.util.Set;

public final class GenericEconomyAdapter implements ServerAdapter {
    private static final Set<String> COMMANDS = Set.of(
            "worth", "ah", "auction", "bal", "balance", "baltop", "shop", "sell", "price"
    );

    @Override
    public String id() {
        return "generic";
    }

    @Override
    public Set<String> knownEconomyCommands() {
        return COMMANDS;
    }

    @Override
    public String limitations() {
        return "Reads only commands and responses visible to this client. Server command names and output formats vary.";
    }
}
