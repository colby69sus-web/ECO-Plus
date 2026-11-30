package dev.ecoplus.screens;

import dev.ecoplus.economy.EconomyEvidenceStore;
import dev.ecoplus.economy.EconomyWorkspace;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** Player review step for conservative /worth price candidates. Nothing is saved without confirmation. */
public final class WorthImportScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TILE = 0xFF141F2B;
    private static final int BORDER = 0xFF29394A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARN = 0xFFFFC779;
    private static final int ROW_HEIGHT = 66;

    private final Screen parent;
    private int left, top, panelWidth, panelHeight;
    private int viewportTop, viewportBottom, scrollOffset;
    private List<EconomyEvidenceStore.WorthPriceObservation> candidates = List.of();
    private String notice = "Detected rows are unverified. Review each one before saving.";
    private int visibleRows;

    public WorthImportScreen(Screen parent) {
        super(Component.literal("ECO+ Worth Import"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        candidates = EconomyEvidenceStore.worthCandidates();
        panelWidth = Math.max(280, Math.min(680, width - 24));
        panelHeight = Math.max(240, Math.min(460, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        viewportTop = top + 100;
        viewportBottom = top + panelHeight - 52;
        visibleRows = Math.max(0, (viewportBottom - viewportTop) / ROW_HEIGHT);

        addRenderableWidget(Button.builder(Component.literal("Clear candidates"), b -> {
            EconomyEvidenceStore.clearWorthCandidates();
            scrollOffset = 0;
            notice = "Unverified candidates cleared.";
            init();
        }).bounds(left + 18, top + 64, 132, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Open market"), b ->
                minecraft.setScreen(new EconomyScreen(this)))
                .bounds(left + 158, top + 64, 104, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());

        int maxScroll = Math.max(0, candidates.size() - visibleRows);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        for (int row = 0; row < visibleRows; row++) {
            int index = scrollOffset + row;
            if (index >= candidates.size()) break;
            EconomyEvidenceStore.WorthPriceObservation observation = candidates.get(index);
            int y = viewportTop + row * ROW_HEIGHT;
            addRenderableWidget(Button.builder(Component.literal("Confirm & save"), b -> confirm(observation))
                    .bounds(left + 18, y + 40, 112, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Ignore"), b -> {
                EconomyEvidenceStore.removeWorthCandidate(observation);
                notice = "Candidate ignored.";
                init();
            }).bounds(left + 138, y + 40, 88, 20).build());
        }
    }

    private void confirm(EconomyEvidenceStore.WorthPriceObservation observation) {
        try {
            String displayName = observation.candidate().itemName().trim();
            String itemPath = displayName.toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9_.-]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (itemPath.isBlank()) throw new IllegalArgumentException("Invalid item name.");
            String itemId;
            boolean vanillaItem = false;
            if (itemPath.contains(":")) {
                itemId = itemPath;
            } else {
                Identifier vanillaId = Identifier.fromNamespaceAndPath("minecraft", itemPath);
                vanillaItem = BuiltInRegistries.ITEM.containsKey(vanillaId);
                itemId = vanillaItem ? vanillaId.toString() : "server:" + itemPath;
            }

            EconomyWorkspace.get().recordQuote(
                    itemId,
                    displayName,
                    "Server /worth",
                    observation.candidate().totalPrice(),
                    observation.candidate().quantity(),
                    "User-confirmed visible /worth output"
            );
            EconomyEvidenceStore.removeWorthCandidate(observation);
            notice = vanillaItem
                    ? "Saved " + displayName + " as a user-confirmed vanilla item price."
                    : "Saved " + displayName + " as a custom server item. It will not match vanilla inventory automatically.";
            init();
        } catch (RuntimeException ex) {
            notice = "Could not save this candidate. Check the item name and price.";
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        if (mouseX >= left && mouseX <= left + panelWidth
                && mouseY >= viewportTop && mouseY <= viewportBottom) {
            int maxScroll = Math.max(0, candidates.size() - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll,
                    scrollOffset - (int) Math.signum(verticalAmount)));
            init();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.fill(left + 16, top + 92, left + panelWidth - 16, top + 93, BORDER);
        graphics.drawString(font, "ECO+  /  WORTH IMPORT", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Strictly parsed visible /worth rows · user confirmation required",
                left + 18, top + 38, MUTED);
        graphics.drawString(font, candidates.size() + " unverified candidate(s)",
                left + 18, top + 50, WARN);

        graphics.enableScissor(left + 12, viewportTop, left + panelWidth - 12, viewportBottom);
        for (int row = 0; row < visibleRows; row++) {
            int index = scrollOffset + row;
            if (index >= candidates.size()) break;
            var observation = candidates.get(index);
            int y = viewportTop + row * ROW_HEIGHT;
            graphics.fill(left + 16, y, left + panelWidth - 16, y + ROW_HEIGHT - 3, TILE);
            graphics.drawString(font, fit(observation.candidate().itemName(), panelWidth - 56),
                    left + 24, y + 7, TEXT);
            String price = observation.candidate().totalPrice().toPlainString()
                    + " total · " + observation.candidate().quantity() + " item(s)";
            graphics.drawString(font, fit(price, panelWidth - 56), left + 24, y + 23, ACCENT);
        }
        graphics.disableScissor();

        if (candidates.isEmpty()) {
            graphics.drawCenteredString(font,
                    "No candidates yet. Run /worth in chat, then review parsed rows here.",
                    width / 2, viewportTop + 18, MUTED);
        } else {
            int maxScroll = Math.max(0, candidates.size() - visibleRows);
            if (maxScroll > 0) {
                graphics.drawString(font, "Scroll to review more rows",
                        left + 18, viewportBottom + 6, MUTED);
            }
        }
        graphics.drawString(font, notice, left + 18, top + panelHeight - 42,
                notice.startsWith("Could not") ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private String fit(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String shortened = value;
        while (shortened.length() > 3 && font.width(shortened + "...") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened + "...";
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
