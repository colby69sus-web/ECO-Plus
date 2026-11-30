package dev.ecoplus.extras;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Local reminders. Notifications are client-side chat messages; no network request is made. */
public final class ReminderService {
    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;
    private static final long CHECK_INTERVAL_MILLIS = 1_000L;
    private static long lastCheckEpochMillis = Long.MIN_VALUE;

    private ReminderService() { }

    public static void tick(Minecraft client, long nowEpochMillis) {
        if (client == null || client.player == null) return;

        // Reminder deadlines do not need 20 checks per second. One check per
        // second is responsive while avoiding repeated list parsing/allocations.
        if (lastCheckEpochMillis != Long.MIN_VALUE) {
            long elapsed = nowEpochMillis - lastCheckEpochMillis;
            if (elapsed >= 0 && elapsed < CHECK_INTERVAL_MILLIS) return;
        }
        lastCheckEpochMillis = nowEpochMillis;

        FeatureDataStore data = FeatureDataStore.get();
        if (!data.extrasEnabled || !data.isFeatureEnabled("reminders") || data.reminders.isEmpty()) return;

        List<String> updated = new ArrayList<>(data.reminders.size());
        boolean changed = false;
        for (String raw : data.reminders) {
            String[] parts = raw == null ? new String[0] : raw.split("\\|", 3);
            if (parts.length != 3) {
                changed = true;
                continue;
            }
            try {
                long due = Long.parseLong(parts[0]);
                boolean daily = Boolean.parseBoolean(parts[1]);
                String message = parts[2];
                if (due <= nowEpochMillis) {
                    client.player.displayClientMessage(Component.literal("ECO+ reminder: " + message), false);
                    changed = true;
                    if (daily) {
                        updated.add((nowEpochMillis + DAY_MILLIS) + "|true|" + message);
                    }
                } else {
                    updated.add(raw);
                }
            } catch (RuntimeException malformed) {
                changed = true;
            }
        }
        if (changed) {
            data.reminders = updated;
            data.save();
        }
    }
}
