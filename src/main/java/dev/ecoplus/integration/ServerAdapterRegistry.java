package dev.ecoplus.integration;

import dev.ecoplus.config.AssistantConfig;

public final class ServerAdapterRegistry {
    private static final ServerAdapter GENERIC = new GenericEconomyAdapter();
    private static final ServerAdapter DONUT = new DonutSmpAdapter();

    private ServerAdapterRegistry() {
    }

    public static ServerAdapter selected() {
        AssistantConfig config = AssistantConfig.load();
        return "donutsmp".equalsIgnoreCase(config.serverProfile) ? DONUT : GENERIC;
    }
}
