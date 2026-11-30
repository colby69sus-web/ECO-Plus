package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;

/** Local-only waypoint list. It stores coordinates and never teleports or sends commands. */
public final class WaypointsScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TILE = 0xFF141F2B;
    private static final int BORDER = 0xFF29394A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARN = 0xFFFFC779;

    private final Screen parent;
    private final FeatureDataStore data = FeatureDataStore.get();
    private EditBox label;
    private int left, top, panelWidth, panelHeight;
    private String notice = "Waypoints are private and saved on this device.";

    public WaypointsScreen(Screen parent) {
        super(Component.literal("ECO+ Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(620, width - 24));
        panelHeight = Math.max(240, Math.min(460, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        label = addRenderableWidget(new EditBox(font, left + 18, top + 72,
                panelWidth - 36, 22, Component.literal("Waypoint name")));
        label.setHint(Component.literal("Name this location (optional)"));
        label.setMaxLength(48);

        int gap = 4;
        int buttonWidth = (panelWidth - 36 - gap * 3) / 4;
        addRenderableWidget(Button.builder(Component.literal("Save current"), b -> saveCurrent())
                .bounds(left + 18, top + 106, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Copy latest"), b -> copyLatest())
                .bounds(left + 18 + buttonWidth + gap, top + 106, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Remove latest"), b -> removeLatest())
                .bounds(left + 18 + (buttonWidth + gap) * 2, top + 106, buttonWidth, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Clear all"), b -> {
            data.waypoints.clear();
            save("All local waypoints cleared.");
            init();
        }).bounds(left + 18 + (buttonWidth + gap) * 3, top + 106, buttonWidth, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    private void saveCurrent() {
        if (minecraft == null || minecraft.player == null || minecraft.level == null) {
            notice = "Join a world before saving your current location.";
            return;
        }
        BlockPos pos = minecraft.player.blockPosition();
        String dimension = minecraft.level.dimension().toString().replace("|", "/");
        String name = label.getValue().trim().replace("|", "/");
        if (name.isBlank()) name = "Waypoint " + (data.waypoints.size() + 1);
        String record = pos.getX() + "|" + pos.getY() + "|" + pos.getZ()
                + "|" + dimension + "|" + name;
        data.waypoints.add(0, record);
        while (data.waypoints.size() > 100) data.waypoints.remove(data.waypoints.size() - 1);
        save("Saved " + name + " at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ".");
        label.setValue("");
    }

    private void copyLatest() {
        if (data.waypoints.isEmpty()) {
            notice = "There are no saved waypoints yet.";
            return;
        }
        String[] parts = data.waypoints.get(0).split("\\|", 5);
        if (parts.length != 5) {
            notice = "The latest saved waypoint is invalid.";
            return;
        }
        minecraft.keyboardHandler.setClipboard(parts[0] + " " + parts[1] + " " + parts[2]);
        notice = "Latest waypoint coordinates copied to clipboard.";
    }

    private void removeLatest() {
        if (data.waypoints.isEmpty()) {
            notice = "There are no saved waypoints to remove.";
            return;
        }
        data.waypoints.remove(0);
        save("Latest waypoint removed.");
        init();
    }

    private void save(String text) {
        try {
            data.save();
            notice = text;
        } catch (RuntimeException ex) {
            notice = "Could not save local waypoints.";
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.fill(left + 16, top + 60, left + panelWidth - 16, top + 61, BORDER);
        graphics.drawString(font, "ECO+  /  LOCAL WAYPOINTS", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Saved locations: " + data.waypoints.size()
                + " · No server requests or movement actions", left + 18, top + 38, MUTED);
        graphics.drawString(font, "YOUR LOCATIONS", left + 18, top + 146, ACCENT);

        int visible = Math.max(0, Math.min(12, (panelHeight - 196) / 22));
        if (data.waypoints.isEmpty()) {
            graphics.drawString(font, "No locations saved. Stand somewhere and press Save current.",
                    left + 18, top + 172, MUTED);
        }
        for (int i = 0; i < Math.min(visible, data.waypoints.size()); i++) {
            String[] parts = data.waypoints.get(i).split("\\|", 5);
            if (parts.length != 5) continue;
            int y = top + 166 + i * 22;
            graphics.fill(left + 16, y - 3, left + panelWidth - 16, y + 16, TILE);
            String name = parts[4].length() > 24 ? parts[4].substring(0, 21) + "..." : parts[4];
            graphics.drawString(font, name + "  " + parts[0] + " " + parts[1] + " " + parts[2],
                    left + 22, y, TEXT);
            String dimension = parts[3].length() > 34 ? parts[3].substring(0, 31) + "..." : parts[3];
            graphics.drawString(font, dimension, left + panelWidth - 18 - font.width(dimension),
                    y, MUTED);
        }
        if (data.waypoints.size() > visible && visible > 0) {
            graphics.drawString(font, (data.waypoints.size() - visible) + " more saved location(s) not shown.",
                    left + 18, top + panelHeight - 54, MUTED);
        }
        graphics.drawString(font, notice, left + 18, top + panelHeight - 42,
                notice.startsWith("Join") || notice.startsWith("There") || notice.startsWith("Could")
                        ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
