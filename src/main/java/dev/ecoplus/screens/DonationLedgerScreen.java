package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;

/** Local donation ledger for amounts the streamer has personally verified. */
public final class DonationLedgerScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARN = 0xFFFFC779;

    private final Screen parent;
    private final FeatureDataStore data = FeatureDataStore.get();
    private EditBox donor, amount, note;
    private int left, top, panelWidth, panelHeight;
    private String notice = "Only manually verified donations are recorded.";

    public DonationLedgerScreen(Screen parent) {
        super(Component.literal("ECO+ Donation Ledger"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(600, width - 24));
        panelHeight = Math.max(240, Math.min(440, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        donor = addRenderableWidget(new EditBox(font, left + 18, top + 72,
                panelWidth - 36, 22, Component.literal("Donor name")));
        donor.setHint(Component.literal("Donor name"));
        amount = addRenderableWidget(new EditBox(font, left + 18, top + 102,
                panelWidth - 36, 22, Component.literal("Amount")));
        amount.setHint(Component.literal("Amount received"));
        note = addRenderableWidget(new EditBox(font, left + 18, top + 132,
                panelWidth - 36, 22, Component.literal("Note (optional)")));
        note.setHint(Component.literal("Note (optional)"));
        note.setMaxLength(80);

        addRenderableWidget(Button.builder(Component.literal("Record verified donation"), b -> addDonation())
                .bounds(left + 18, top + 164, 190, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    private void addDonation() {
        try {
            String name = donor.getValue().trim();
            BigDecimal value = new BigDecimal(amount.getValue().trim());
            if (name.isBlank() || name.length() > 32 || value.signum() <= 0) {
                throw new IllegalArgumentException();
            }
            data.donationTotal = data.donationTotal.add(value);
            String entry = java.time.Instant.now() + " | " + name + " | "
                    + value.toPlainString() + (note.getValue().isBlank()
                    ? "" : " | " + note.getValue().trim());
            data.donationHistory.add(0, entry);
            while (data.donationHistory.size() > 100) data.donationHistory.remove(data.donationHistory.size() - 1);
            data.save();
            notice = "Verified donation recorded.";
            donor.setValue("");
            amount.setValue("");
            note.setValue("");
        } catch (RuntimeException ex) {
            notice = "Enter a donor name and a positive amount.";
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.drawString(font, "ECO+  /  DONATION LEDGER", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Recorded total: " + data.donationTotal.toPlainString(),
                left + 18, top + 46, ACCENT);
        graphics.drawString(font, "Recent verified donations", left + 18, top + 204, ACCENT);
        int visibleDonations = Math.max(0, Math.min(10, (panelHeight - 236) / 14));
        for (int i = 0; i < Math.min(visibleDonations, data.donationHistory.size()); i++) {
            String line = data.donationHistory.get(i);
            if (line.length() > 82) line = line.substring(0, 79) + "...";
            graphics.drawString(font, line, left + 18, top + 224 + i * 14, MUTED);
        }
        if (data.donationHistory.size() > visibleDonations) {
            graphics.drawString(font, (data.donationHistory.size() - visibleDonations)
                    + " more records not shown.", left + 18, top + panelHeight - 64, MUTED);
        }
        graphics.drawString(font, notice, left + 18, top + panelHeight - 48,
                notice.startsWith("Enter") ? WARN : MUTED);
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
