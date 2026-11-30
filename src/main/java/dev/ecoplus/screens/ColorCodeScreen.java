package dev.ecoplus.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;


/** Local text-format preview and clipboard helper; it never sends a chat command. */
public final class ColorCodeScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;

    private record ColorOption(String label, String code, int preview) { }
    private static final ColorOption[] COLORS = {
            new ColorOption("White", "&f", 0xFFFFFFFF),
            new ColorOption("Green", "&a", 0xFF55FF55),
            new ColorOption("Aqua", "&b", 0xFF55FFFF),
            new ColorOption("Gold", "&6", 0xFFFFAA00),
            new ColorOption("Red", "&c", 0xFFFF5555),
            new ColorOption("Pink", "&d", 0xFFFF55FF),
            new ColorOption("Yellow", "&e", 0xFFFFFF55),
            new ColorOption("Gray", "&7", 0xFFAAAAAA)
    };

    private final Screen parent;
    private EditBox textInput;
    private ColorOption selected = COLORS[0];
    private int left, top, panelWidth, panelHeight;
    private String notice = "Choose a color, enter text, then copy the formatted result.";

    public ColorCodeScreen(Screen parent) {
        super(Component.literal("ECO+ Text Format Helper"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(560, width - 24));
        panelHeight = Math.max(220, Math.min(320, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        textInput = addRenderableWidget(new EditBox(font, left + 18, top + 64,
                panelWidth - 36, 24, Component.literal("Text to format")));
        textInput.setHint(Component.literal("Enter text to format..."));
        textInput.setMaxLength(120);

        int gap = 4;
        int buttonWidth = (panelWidth - 36 - gap * 3) / 4;
        for (int i = 0; i < COLORS.length; i++) {
            final ColorOption option = COLORS[i];
            int row = i / 4;
            int col = i % 4;
            addRenderableWidget(Button.builder(Component.literal(option.label()), b -> {
                selected = option;
                notice = "Selected " + option.label() + " (" + option.code() + ").";
            }).bounds(left + 18 + col * (buttonWidth + gap),
                    top + 108 + row * 26, buttonWidth, 22).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Copy formatted text"), b -> {
            String raw = textInput.getValue().trim();
            if (raw.isBlank()) {
                notice = "Enter some text first.";
                return;
            }
            minecraft.keyboardHandler.setClipboard(selected.code() + raw + "&r");
            notice = "Formatted text copied. Paste it yourself where supported.";
        }).bounds(left + 18, top + 174, 170, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.drawString(font, "ECO+  /  TEXT FORMAT HELPER", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Preview and copy legacy formatting codes. Nothing is sent automatically.",
                left + 18, top + 38, MUTED);
        graphics.drawString(font, "Selected: " + selected.label() + "  " + selected.code(),
                left + 18, top + 92, selected.preview());
        graphics.drawString(font, "Preview:", left + 18, top + 166, MUTED);
        String previewText = textInput == null || textInput.getValue().isBlank()
                ? "Your text here" : textInput.getValue();
        graphics.drawString(font, previewText, left + 72, top + 166, selected.preview());
        graphics.drawString(font, notice, left + 18, top + panelHeight - 48, MUTED);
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
