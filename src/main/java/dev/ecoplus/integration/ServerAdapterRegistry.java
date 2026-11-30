package dev.ecoplus.integration;

import dev.ecoplus.config.AssistantConfig;
import net.minecraft.client.Minecraft;

import java.util.Locale;

public final class ServerAdapterRegistry {
    private static final ServerAdapter GENERIC = new GenericEconomyAdapter();
    private static final ServerAdapter DONUT = new DonutSmpAdapter();

    private ServerAdapterRegistry() {
    }

    public static ServerAdapter selected() {
        Minecraft client = Minecraft.getInstance();
        var server = client.getCurrentServer();
        return selected(server == null ? "" : server.ip);
    }

    public static ServerAdapter selected(String serverAddress) {
        AssistantConfig config = AssistantConfig.load();
        String profile = config.serverProfile == null
                ? "auto"
                : config.serverProfile.trim().toLowerCase(Locale.ROOT);

        if (profile.equals("donutsmp")) {
            return DONUT;
        }

        if (profile.equals("auto")
                && serverAddress != null
                && serverAddress.toLowerCase(Locale.ROOT).contains("donut")) {
            return DONUT;
        }

        return GENERIC;
    }
}
