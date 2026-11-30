package dev.ecoplus.awareness;

import dev.ecoplus.economy.EconomyEvidenceStore;
import dev.ecoplus.chat.ChatFeatureService;
import dev.ecoplus.integration.ServerAdapter;
import dev.ecoplus.integration.ServerAdapterRegistry;
import dev.ecoplus.features.FeatureDataStore;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

public final class ServerMessageCapture {
    private static boolean registered;

    private ServerMessageCapture() {
    }

    public static synchronized void register() {
        if (registered) return;
        registered = true;

        ClientSendMessageEvents.COMMAND.register(command -> {
            ChatFeatureService.onOutgoingCommand(command);
            ServerAdapter adapter = ServerAdapterRegistry.selected();
            if (FeatureDataStore.get().isFeatureEnabled("market-prices")
                    && adapter.supports(command)) {
                EconomyEvidenceStore.recordCommand(command);
            }
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                ChatFeatureService.shouldAllowMessage(message.getString()));
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signedMessage, sender, params, timestamp) ->
                ChatFeatureService.shouldAllowMessage(message.getString()));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (FeatureDataStore.get().isFeatureEnabled("market-prices")) {
                EconomyEvidenceStore.recordServerMessage(
                        text,
                        overlay ? "server action bar" : "server message"
                );
            }
            ChatFeatureService.onVisibleMessage(text);
        });

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, timestamp) -> {
            String text = message.getString();
            if (FeatureDataStore.get().isFeatureEnabled("market-prices")) {
                EconomyEvidenceStore.recordServerMessage(text, "visible chat");
            }
            ChatFeatureService.onVisibleMessage(text);
        });
    }
}
