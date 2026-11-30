package dev.ecoplus;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ecoplus.screens.AssistantScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint for ECO+.
 *
 * <p>Client-only features are registered here. Feature logic lives in
 * dedicated packages so the entrypoint remains small.</p>
 */
public final class EcoPlusClient implements ClientModInitializer {
    public static final String MOD_ID = "ecoplus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private KeyMapping openAssistantKey;

    @Override
    public void onInitializeClient() {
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

                if (client.screen instanceof AssistantScreen) {
                    client.setScreen(null);
                } else {
                    client.setScreen(new AssistantScreen());
                }
            }
        });

        LOGGER.info("ECO+ initialized. Press J to open the assistant (rebindable in Controls).");
    }
}
