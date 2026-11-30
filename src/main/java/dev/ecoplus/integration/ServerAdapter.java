package dev.ecoplus.integration;

import java.util.Set;

public interface ServerAdapter {
    String id();
    Set<String> knownEconomyCommands();

    default boolean supports(String command) {
        if (command == null || command.isBlank()) return false;
        String root = command.replaceFirst("^/", "").split("\\s+", 2)[0].toLowerCase();
        return knownEconomyCommands().contains(root);
    }

    String limitations();
}
