package dev.ecoplus.awareness;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Bounded, read-only snapshot of information already exposed to the Minecraft client.
 * A snapshot is only built when the assistant opens or the player refreshes it.
 */
public record GameContextSnapshot(
        boolean available,
        String playerName,
        String serverAddress,
        String dimension,
        String biome,
        String coordinates,
        float health,
        float maxHealth,
        int hunger,
        int armor,
        int experienceLevel,
        int occupiedSlots,
        int inventorySlots,
        List<String> equipment,
        List<String> inventoryItems,
        List<String> nearbyEntities,
        List<String> nearbyBlocks,
        String observedScreen,
        List<String> menuItems
) {
    public GameContextSnapshot {
        equipment = List.copyOf(equipment);
        inventoryItems = List.copyOf(inventoryItems);
        nearbyEntities = List.copyOf(nearbyEntities);
        nearbyBlocks = List.copyOf(nearbyBlocks);
        menuItems = List.copyOf(menuItems);
    }

    public static GameContextSnapshot capture(Minecraft client) {
        String observedScreen = client != null && client.screen != null
                ? client.screen.getTitle().getString()
                : "In-game HUD";
        return capture(client, observedScreen);
    }

    public static GameContextSnapshot capture(Minecraft client, String observedScreen) {
        if (client == null || client.player == null || client.level == null) {
            return new GameContextSnapshot(
                    false, "Unavailable", "Unavailable", "Unavailable", "Unavailable", "Unavailable",
                    0.0F, 0.0F, 0, 0, 0, 0, 0,
                    List.of(), List.of(), List.of(), List.of(),
                    observedScreen == null ? "Unavailable" : observedScreen,
                    List.of()
            );
        }

        var player = client.player;
        Inventory inventory = player.getInventory();
        int slotCount = inventory.getContainerSize();
        int occupied = 0;
        List<String> inventoryItems = new ArrayList<>();

        for (int slot = 0; slot < slotCount; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            occupied++;
            if (inventoryItems.size() < 24) {
                inventoryItems.add(stack.getHoverName().getString() + " x" + stack.getCount());
            }
        }

        List<String> equipment = new ArrayList<>();
        addEquipment(equipment, "Main hand", player.getMainHandItem());
        addEquipment(equipment, "Off hand", player.getOffhandItem());
        addEquipment(equipment, "Head", player.getItemBySlot(EquipmentSlot.HEAD));
        addEquipment(equipment, "Chest", player.getItemBySlot(EquipmentSlot.CHEST));
        addEquipment(equipment, "Legs", player.getItemBySlot(EquipmentSlot.LEGS));
        addEquipment(equipment, "Feet", player.getItemBySlot(EquipmentSlot.FEET));

        BlockPos playerPos = player.blockPosition();
        var serverData = client.getCurrentServer();
        String serverAddress = serverData != null
                ? serverData.ip
                : (client.isSingleplayer() ? "Singleplayer" : "Unknown");
        String dimension = client.level.dimension().identifier().toString();
        String biome = client.level.getBiome(playerPos)
                .unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("unknown");
        String coordinates = String.format(
                Locale.ROOT,
                "%.1f, %.1f, %.1f",
                player.getX(),
                player.getY(),
                player.getZ()
        );

        List<String> entities = client.level
                .getEntities(player, player.getBoundingBox().inflate(16.0D))
                .stream()
                .sorted(Comparator.comparingDouble(player::distanceTo))
                .limit(12)
                .map(entity -> describeEntity(player, entity))
                .toList();

        List<String> blocks = new ArrayList<>();
        for (int y = -1; y <= 1 && blocks.size() < 14; y++) {
            for (int x = -2; x <= 2 && blocks.size() < 14; x++) {
                for (int z = -2; z <= 2 && blocks.size() < 14; z++) {
                    BlockPos pos = playerPos.offset(x, y, z);
                    var state = client.level.getBlockState(pos);
                    if (!state.isAir()) {
                        blocks.add(state.getBlock().getName().getString()
                                + " at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
                    }
                }
            }
        }

        List<String> menuItems = new ArrayList<>();
        String screenTitle = observedScreen == null ? "Unknown" : observedScreen;
        if (client.screen instanceof AbstractContainerScreen<?> containerScreen) {
            screenTitle = containerScreen.getTitle().getString();
            int menuSlotIndex = 0;
            for (var slot : containerScreen.getMenu().slots) {
                ItemStack stack = slot.getItem();
                if (!stack.isEmpty() && menuItems.size() < 100) {
                    menuItems.add("Slot " + menuSlotIndex + ": "
                            + stack.getHoverName().getString() + " x" + stack.getCount());

                    // Item lore is client-visible tooltip text. A small per-stack cap
                    // keeps large server menus from creating oversized AI prompts.
                    var tooltipLines = stack.getTooltipLines(
                            net.minecraft.world.item.Item.TooltipContext.of(client.level),
                            player,
                            net.minecraft.world.item.TooltipFlag.NORMAL
                    );
                    for (int lineIndex = 1;
                         lineIndex < tooltipLines.size() && lineIndex <= 5 && menuItems.size() < 100;
                         lineIndex++) {
                        String loreLine = tooltipLines.get(lineIndex).getString().trim();
                        if (!loreLine.isBlank()) {
                            menuItems.add("  " + loreLine);
                        }
                    }
                }
                menuSlotIndex++;
            }
        }

        return new GameContextSnapshot(
                true,
                player.getName().getString(),
                serverAddress,
                dimension,
                biome,
                coordinates,
                player.getHealth(),
                player.getMaxHealth(),
                player.getFoodData().getFoodLevel(),
                player.getArmorValue(),
                player.experienceLevel,
                occupied,
                slotCount,
                equipment,
                inventoryItems,
                entities,
                blocks,
                screenTitle,
                menuItems
        );
    }

    private static void addEquipment(List<String> target, String label, ItemStack stack) {
        target.add(label + ": " + (stack.isEmpty()
                ? "Empty"
                : stack.getHoverName().getString() + " x" + stack.getCount()));
    }

    private static String describeEntity(Entity player, Entity entity) {
        double distance = player.distanceTo(entity);
        return entity.getName().getString()
                + " (" + entity.getType().getDescription().getString() + ", "
                + String.format(Locale.ROOT, "%.1f", distance) + " blocks away)";
    }

    public List<String> displayLines() {
        if (!available) {
            return List.of("No active player session.", "Join a world to populate this panel.");
        }

        List<String> lines = new ArrayList<>();
        lines.add("Player: " + playerName);
        lines.add("Server: " + serverAddress);
        lines.add("Dimension: " + dimension);
        lines.add("Biome: " + biome);
        lines.add("Position: " + coordinates);
        lines.add(String.format(Locale.ROOT, "Health: %.1f / %.1f", health, maxHealth));
        lines.add("Hunger: " + hunger + "/20");
        lines.add("Armor: " + armor);
        lines.add("XP level: " + experienceLevel);
        lines.add("Inventory: " + occupiedSlots + "/" + inventorySlots);

        lines.add("Equipment:");
        lines.addAll(equipment);
        lines.add("Inventory:");
        lines.addAll(inventoryItems);
        lines.add("Nearby entities:");
        lines.addAll(nearbyEntities);
        lines.add("Nearby blocks:");
        lines.addAll(nearbyBlocks);
        lines.add("Observed screen: " + observedScreen);
        lines.add("Visible menu entries:");
        lines.addAll(menuItems);
        return lines;
    }

    public String toPromptContext() {
        if (!available) {
            return "The player is not currently in a world.";
        }

        StringBuilder result = new StringBuilder();
        for (String line : displayLines()) {
            result.append(line).append('\n');
        }
        return result.toString();
    }
}
