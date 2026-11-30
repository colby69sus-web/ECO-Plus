package dev.ecoplus;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ecoplus.ai.AssistantService;
import dev.ecoplus.awareness.GameContextSnapshot;
import dev.ecoplus.awareness.ServerMessageCapture;
import dev.ecoplus.config.AssistantConfig;
import dev.ecoplus.screens.AssistantScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for ECO+. It only registers client-side integrations.
 */
public final class EcoPlusClient implements ClientModInitializer {
    public static final String MOD_ID = "ecoplus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private KeyMapping openAssistantKey;

    @Override
    public void onInitializeClient() {
        AssistantConfig.load();
        ServerMessageCapture.register();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "assistant")
        );

        openAssistantKey = KeyBindingHelper.registerKeyBinding(
                new KeyMapping(
                        "key.ecoplus.open_assistant",
                        InputConstants.Type.KEYSYM,
                        InputConstants.KEY_J,
                        category
                )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openAssistantKey.consumeClick()) {
                if (client.player == null) {
                    continue;
                }

                // This is an open key, not a toggle: typing the bound letter
                // in the assistant must never close it. Avoid stealing input
                // while the player is typing in Minecraft chat.
                if (client.screen instanceof AssistantScreen
                        || client.screen instanceof ChatScreen) {
                    continue;
                }

                GameContextSnapshot snapshot = GameContextSnapshot.capture(client);
                client.setScreen(new AssistantScreen(snapshot));
            }
        });

        LOGGER.info(
                "ECO+ initialized. Press J to open the assistant. Active provider: {}",
                AssistantService.providerLabel()
        );
    }
}
