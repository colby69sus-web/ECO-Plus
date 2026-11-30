package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.time.Instant;

/** Simple local reminder manager with optional 24-hour repetition. */
public final class ReminderScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARN = 0xFFFFC779;

    private final Screen parent;
    private final FeatureDataStore data = FeatureDataStore.get();
    private EditBox message, delay;
    private boolean daily;
    private int left, top, panelWidth, panelHeight;
    private String notice = "Reminders stay on this device and appear in your in-game chat.";

    public ReminderScreen(Screen parent) {
        super(Component.literal("ECO+ Reminders"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(560, width - 24));
        panelHeight = Math.max(240, Math.min(440, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        message = addRenderableWidget(new EditBox(font, left + 18, top + 70,
                panelWidth - 36, 22, Component.literal("Reminder text")));
        message.setHint(Component.literal("What should ECO+ remind you about?"));
        message.setMaxLength(120);

        delay = addRenderableWidget(new EditBox(font, left + 18, top + 102,
                120, 22, Component.literal("Minutes")));
        delay.setValue("30");
        delay.setHint(Component.literal("Minutes"));

        addRenderableWidget(Button.builder(Component.literal("Repeat: " + (daily ? "Daily" : "Once")),
                b -> {
                    daily = !daily;
                    init();
                }).bounds(left + 148, top + 102, 120, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Add reminder"), b -> addReminder())
                .bounds(left + 18, top + 136, 130, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Clear all"), b -> {
            data.reminders.clear();
            save("All reminders cleared.");
            init();
        }).bounds(left + 158, top + 136, 100, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    private void addReminder() {
        try {
            long minutes = Long.parseLong(delay.getValue().trim());
            data.addReminder(message.getValue(), minutes, daily);
            notice = "Reminder saved.";
            message.setValue("");
            delay.setValue("30");
            init();
        } catch (RuntimeException ex) {
            notice = "Enter a reminder and a delay from 1 to 10080 minutes.";
        }
    }

    private void save(String text) {
        try {
            data.save();
            notice = text;
        } catch (RuntimeException ex) {
            notice = "Could not save reminders.";
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.drawString(font, "ECO+  /  REMINDERS", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Upcoming reminders: " + data.reminders.size(), left + 18, top + 42, ACCENT);
        int visibleReminders = Math.max(0, Math.min(10, (panelHeight - 224) / 16));
        for (int i = 0; i < Math.min(visibleReminders, data.reminders.size()); i++) {
            String[] parts = data.reminders.get(i).split("\\|", 3);
            if (parts.length != 3) continue;
            String dueText;
            try {
                dueText = Instant.ofEpochMilli(Long.parseLong(parts[0])).toString();
            } catch (RuntimeException ex) {
                dueText = "Invalid time";
            }
            String text = (parts[1].equalsIgnoreCase("true") ? "Daily · " : "Once · ")
                    + dueText + " · " + parts[2];
            if (text.length() > 84) text = text.substring(0, 81) + "...";
            graphics.drawString(font, text, left + 18, top + 174 + i * 16, MUTED);
        }
        if (data.reminders.size() > visibleReminders && visibleReminders > 0) {
            graphics.drawString(font, (data.reminders.size() - visibleReminders)
                    + " more reminder(s) not shown.", left + 18, top + panelHeight - 64, MUTED);
        }
        graphics.drawString(font, notice, left + 18, top + panelHeight - 48,
                notice.startsWith("Enter") || notice.startsWith("Could not") ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            minecraft.setScreen(parent);
            return true;
        }
        return super.keyPressed(event);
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
