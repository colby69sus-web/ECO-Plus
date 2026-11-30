package dev.ecoplus.awareness;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A small, read-only snapshot of information already available to the client.
 *
 * <p>This snapshot is local data. It is not uploaded or sent to an AI provider.
 * The assistant can later pass an explicitly approved snapshot to a provider.</p>
 */
public record GameContextSnapshot(
        boolean available,
        String dimension,
        String coordinates,
        float health,
        int hunger,
        int experienceLevel,
        int occupiedSlots,
        int inventorySlots,
        List<String> inventoryPreview
) {
    public GameContextSnapshot {
        inventoryPreview = List.copyOf(inventoryPreview);
    }

    public static GameContextSnapshot capture(Minecraft client) {
        if (client == null || client.player == null || client.level == null) {
            return new GameContextSnapshot(
                    false, "Unavailable", "Unavailable", 0.0F, 0, 0, 0, 0,
                    List.of("Join a world to view your game context.")
            );
        }

        var player = client.player;
        Inventory inventory = player.getInventory();
        int slotCount = inventory.getContainerSize();
        int occupied = 0;
        List<String> preview = new ArrayList<>();

        for (int slot = 0; slot < slotCount; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }

            occupied++;
            if (preview.size() < 6) {
                preview.add(stack.getHoverName().getString() + " x" + stack.getCount());
            }
        }

        String dimension = client.level.dimension().identifier().toString();
        String coordinates = String.format(
                Locale.ROOT,
                "%.1f, %.1f, %.1f",
                player.getX(),
                player.getY(),
                player.getZ()
        );

        if (preview.isEmpty()) {
            preview.add("No items in inventory.");
        }

        return new GameContextSnapshot(
                true,
                dimension,
                coordinates,
                player.getHealth(),
                player.getFoodData().getFoodLevel(),
                player.experienceLevel,
                occupied,
                slotCount,
                preview
        );
    }

    public List<String> displayLines() {
        if (!available) {
            return List.of("No active player session.", "Join a world to populate this panel.");
        }

        List<String> lines = new ArrayList<>();
        lines.add("Dimension: " + dimension);
        lines.add("Position: " + coordinates);
        lines.add(String.format(Locale.ROOT, "Health: %.1f", health));
        lines.add("Hunger: " + hunger + "/20");
        lines.add("XP level: " + experienceLevel);
        lines.add("Inventory slots: " + occupiedSlots + "/" + inventorySlots);
        lines.add("Inventory preview:");

        for (String item : inventoryPreview) {
            lines.add("- " + item);
        }

        return lines;
    }
}
