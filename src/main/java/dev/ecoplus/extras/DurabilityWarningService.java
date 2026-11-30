package dev.ecoplus.extras;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.Set;

/** Warns once per item slot when durability falls below the player's chosen threshold. */
public final class DurabilityWarningService {
    private static final Set<String> WARNED_SLOTS = new HashSet<>();

    private DurabilityWarningService() { }

    public static void tick(Minecraft client) {
        FeatureDataStore data = FeatureDataStore.get();
        if (!data.durabilityWarningsEnabled || !data.isFeatureEnabled("durability-warnings")
                || client == null || client.player == null) {
            if (!data.durabilityWarningsEnabled) WARNED_SLOTS.clear();
            return;
        }

        var inventory = client.player.getInventory();
        Set<String> currentLowSlots = new HashSet<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            var stack = inventory.getItem(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) continue;

            int maximum = stack.getMaxDamage();
            if (maximum <= 0) continue;
            int remaining = Math.max(0, maximum - stack.getDamageValue());
            int percent = (int) Math.round(remaining * 100.0 / maximum);
            String key = slot + "|" + BuiltInRegistries.ITEM.getKey(stack.getItem());

            if (percent <= data.durabilityWarningPercent) {
                currentLowSlots.add(key);
                if (WARNED_SLOTS.add(key)) {
                    client.player.displayClientMessage(Component.literal(
                            "ECO+ durability warning: " + stack.getHoverName().getString()
                                    + " has " + percent + "% durability remaining."), false);
                }
            }
        }
        WARNED_SLOTS.retainAll(currentLowSlots);
    }
}
