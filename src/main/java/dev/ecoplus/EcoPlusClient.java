package dev.ecoplus;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ecoplus.ai.AssistantService;
import dev.ecoplus.awareness.GameContextSnapshot;
import dev.ecoplus.awareness.ServerMessageCapture;
import dev.ecoplus.chat.ChatFeatureService;
import dev.ecoplus.config.AssistantConfig;
import dev.ecoplus.features.FeatureDataStore;
import dev.ecoplus.extras.ReminderService;
import dev.ecoplus.extras.DurabilityWarningService;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import dev.ecoplus.hud.EconomyHudRenderer;
import dev.ecoplus.screens.AssistantScreen;
import dev.ecoplus.screens.FeatureHubScreen;
import dev.ecoplus.screens.FeatureDirectoryScreen;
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
    private KeyMapping openHubKey;

    @Override
    public void onInitializeClient() {
        AssistantConfig.load();
        ServerMessageCapture.register();
        EconomyHudRenderer.register();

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
        openHubKey = KeyBindingHelper.registerKeyBinding(
                new KeyMapping(
                        "key.ecoplus.open_hub",
                        InputConstants.Type.KEYSYM,
                        InputConstants.KEY_O,
                        category
                )
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ChatFeatureService.flushPendingSave();
            FeatureDataStore data = FeatureDataStore.get();
            boolean changed = false;
            if (data.farmingSessionActive) {
                data.farmingElapsedMillis += Math.max(0,
                        System.currentTimeMillis() - data.farmingStartedAtEpochMillis);
                data.farmingSessionActive = false;
                data.farmingStartedAtEpochMillis = 0;
                changed = true;
            }
            if (data.minuteTestActive) {
                data.minuteTestActive = false;
                data.minuteTestStartedAtEpochMillis = 0;
                data.minuteTestAccumulatedMillis = 0;
                data.minuteTestLastTickEpochMillis = 0;
                changed = true;
            }
            if (changed) data.save();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long nowEpochMillis = System.currentTimeMillis();
            FeatureDataStore.get().tickMinuteTest(nowEpochMillis);
            ChatFeatureService.tick(nowEpochMillis);
            ReminderService.tick(client, nowEpochMillis);
            DurabilityWarningService.tick(client);
            while (openAssistantKey.consumeClick()) {
                if (client.player == null || client.screen instanceof AssistantScreen
                        || client.screen instanceof ChatScreen) continue;
                GameContextSnapshot snapshot = GameContextSnapshot.capture(client);
                client.setScreen(new AssistantScreen(snapshot));
            }
            while (openHubKey.consumeClick()) {
                if (client.player == null || client.screen instanceof ChatScreen
                        || client.screen instanceof FeatureHubScreen
                        || client.screen instanceof FeatureDirectoryScreen) continue;
                client.setScreen(new FeatureDirectoryScreen(client.screen));
            }
        });

        LOGGER.info(
                "ECO+ initialized. Press J for AI Assistant or O for the module directory. Active provider: {}",
                AssistantService.providerLabel()
        );
    }
}
