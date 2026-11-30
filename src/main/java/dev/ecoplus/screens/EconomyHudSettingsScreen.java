package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings for ECO+'s read-only economy HUD. */
public final class EconomyHudSettingsScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARN = 0xFFFFC779;

    private final Screen parent;
    private final FeatureDataStore data = FeatureDataStore.get();
    private EditBox itemId, xInput, yInput;
    private int left, top, panelWidth, panelHeight;
    private String notice = "The HUD uses local quote history and verified farming totals.";

    public EconomyHudSettingsScreen(Screen parent) {
        super(Component.literal("ECO+ Economy HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(560, width - 24));
        panelHeight = Math.max(240, Math.min(360, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        addRenderableWidget(Button.builder(Component.literal("Economy HUD: "
                        + (data.economyHudEnabled ? "ON" : "OFF")), b -> {
            data.economyHudEnabled = !data.economyHudEnabled;
            save("HUD visibility updated.");
            init();
        }).bounds(left + 18, top + 58, 164, 22).build());

        itemId = addRenderableWidget(new EditBox(font, left + 18, top + 104,
                panelWidth - 36, 22, Component.literal("Watched item ID")));
        itemId.setHint(Component.literal("Optional item ID, e.g. minecraft:diamond"));
        itemId.setValue(data.economyHudItemId == null ? "" : data.economyHudItemId);

        xInput = addRenderableWidget(new EditBox(font, left + 18, top + 146,
                Math.max(100, (panelWidth - 48) / 2), 22, Component.literal("X position")));
        xInput.setValue(Integer.toString(data.economyHudX));
        xInput.setHint(Component.literal("X position"));

        yInput = addRenderableWidget(new EditBox(font,
                left + 30 + Math.max(100, (panelWidth - 48) / 2), top + 146,
                Math.max(100, (panelWidth - 48) / 2), 22, Component.literal("Y position")));
        yInput.setValue(Integer.toString(data.economyHudY));
        yInput.setHint(Component.literal("Y position"));

        addRenderableWidget(Button.builder(Component.literal("Save HUD settings"), b -> saveSettings())
                .bounds(left + 18, top + 184, 150, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    private void saveSettings() {
        try {
            String watched = itemId.getValue().trim();
            if (watched.length() > 96 || watched.contains(" ")) {
                throw new IllegalArgumentException();
            }
            int x = Integer.parseInt(xInput.getValue().trim());
            int y = Integer.parseInt(yInput.getValue().trim());
            if (x < 0 || y < 0) throw new IllegalArgumentException();
            data.economyHudItemId = watched;
            data.economyHudX = Math.min(2000, x);
            data.economyHudY = Math.min(1200, y);
            data.save();
            notice = "HUD settings saved. The overlay updates in-game immediately.";
        } catch (RuntimeException ex) {
            notice = "Enter a valid item ID (or leave it blank) and non-negative X/Y positions.";
        }
    }

    private void save(String message) {
        try {
            data.save();
            notice = message;
        } catch (RuntimeException ex) {
            notice = "Could not save HUD settings.";
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.drawString(font, "ECO+  /  ECONOMY HUD", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Shows saved item prices and manually verified farming totals.",
                left + 18, top + 38, MUTED);
        graphics.drawString(font, "Position is measured from the top-left of the game HUD.",
                left + 18, top + 88, MUTED);
        graphics.drawString(font, "Preview: ECO+ MARKET  ·  Saved prices  ·  Farming totals",
                left + 18, top + 174, ACCENT);
        graphics.drawString(font, notice, left + 18, top + panelHeight - 48,
                notice.startsWith("Enter") || notice.startsWith("Could not") ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            minecraft.setScreen(parent);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
