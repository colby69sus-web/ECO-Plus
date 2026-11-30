package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small settings page for local item durability alerts. */
public final class DurabilitySettingsScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;

    private static final int[] THRESHOLDS = {5, 10, 15, 20, 25, 30, 40, 50};
    private final Screen parent;
    private final FeatureDataStore data = FeatureDataStore.get();
    private int left, top, panelWidth, panelHeight;

    public DurabilitySettingsScreen(Screen parent) {
        super(Component.literal("ECO+ Durability Warnings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(520, width - 24));
        panelHeight = Math.max(220, Math.min(320, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        addRenderableWidget(Button.builder(Component.literal("Warnings: "
                        + (data.durabilityWarningsEnabled ? "ON" : "OFF")), b -> {
            data.durabilityWarningsEnabled = !data.durabilityWarningsEnabled;
            data.save();
            init();
        }).bounds(left + 18, top + 76, 150, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Threshold: "
                        + data.durabilityWarningPercent + "%"), b -> {
            int next = THRESHOLDS[0];
            for (int value : THRESHOLDS) {
                if (value > data.durabilityWarningPercent) {
                    next = value;
                    break;
                }
            }
            data.durabilityWarningPercent = next;
            data.save();
            init();
        }).bounds(left + 18, top + 112, 150, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Reset to 15%"), b -> {
            data.durabilityWarningPercent = 15;
            data.save();
            init();
        }).bounds(left + 18, top + 148, 150, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.drawString(font, "ECO+  /  DURABILITY WARNINGS", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Warn once when an item in your inventory reaches the threshold.",
                left + 18, top + 40, MUTED);
        graphics.drawString(font, "The mod never repairs, moves or uses items.", left + 18, top + 56, MUTED);
        graphics.drawString(font, "Current threshold: " + data.durabilityWarningPercent + "%",
                left + 18, top + 184, ACCENT);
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
