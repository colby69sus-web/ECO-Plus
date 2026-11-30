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
    private int scrollOffset = 0;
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
            scrollOffset = 0;
            save("All reminders cleared.");
            init();
        }).bounds(left + 158, top + 136, 100, 22).build());

        int visible = visibleReminderCount();
        int maxScroll = Math.max(0, data.reminders.size() - visible);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        for (int row = 0; row < Math.min(visible, data.reminders.size() - scrollOffset); row++) {
            final int index = scrollOffset + row;
            addRenderableWidget(Button.builder(Component.literal("Remove"), b -> {
                if (index >= 0 && index < data.reminders.size()) {
                    data.reminders.remove(index);
                    save("Reminder removed.");
                    init();
                }
            }).bounds(left + panelWidth - 82, top + 170 + row * 16, 64, 14).build());
        }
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
        int visibleReminders = visibleReminderCount();
        int maxScroll = Math.max(0, data.reminders.size() - visibleReminders);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        for (int row = 0; row < Math.min(visibleReminders, data.reminders.size() - scrollOffset); row++) {
            String[] parts = data.reminders.get(scrollOffset + row).split("\\|", 3);
            if (parts.length != 3) continue;
            String dueText;
            try {
                dueText = Instant.ofEpochMilli(Long.parseLong(parts[0])).toString();
            } catch (RuntimeException ex) {
                dueText = "Invalid time";
            }
            String text = (parts[1].equalsIgnoreCase("true") ? "Daily · " : "Once · ")
                    + dueText + " · " + parts[2];
            if (text.length() > 54) text = text.substring(0, 51) + "...";
            graphics.drawString(font, text, left + 18, top + 174 + row * 16, MUTED);
        }
        if (maxScroll > 0) {
            graphics.drawString(font, "Scroll for more · " + (scrollOffset + 1) + "–"
                    + Math.min(data.reminders.size(), scrollOffset + visibleReminders)
                    + " of " + data.reminders.size(), left + 18, top + panelHeight - 64, MUTED);
        }
        graphics.drawString(font, notice, left + 18, top + panelHeight - 48,
                notice.startsWith("Enter") || notice.startsWith("Could not") ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private int visibleReminderCount() {
        return Math.max(1, Math.min(10, (panelHeight - 224) / 16));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        if (mouseX >= left && mouseX <= left + panelWidth
                && mouseY >= top + 160 && mouseY <= top + panelHeight - 48) {
            int maxScroll = Math.max(0, data.reminders.size() - visibleReminderCount());
            scrollOffset = Math.max(0, Math.min(maxScroll,
                    scrollOffset - (int) Math.signum(verticalAmount) * 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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
