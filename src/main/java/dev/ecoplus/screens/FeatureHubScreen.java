package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.math.RoundingMode;
import java.util.concurrent.ThreadLocalRandom;

/** Compact feature hub with consistent spacing, navigation and local-first controls. */
public final class FeatureHubScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int SURFACE = 0xFF141F2B;
    private static final int BORDER = 0xFF29394A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int GOOD = 0xFF86D6A5;
    private static final int WARN = 0xFFFFC779;

    private enum Page { HOME, STREAMER, CHAT, EXTRAS, FARMING }

    private final Screen parent;
    private final FeatureDataStore data;
    private Page page = Page.HOME;
    private int left, top, panelWidth, panelHeight, bodyTop, bodyWidth;
    private float verticalScale = 1.0f;

    private int sy(int value) { return Math.round(value * verticalScale); }
    private EditBox primary, secondary, tertiary, fourth, fifth, sixth;
    private String notice = "Your settings and records stay on this device.";

    public FeatureHubScreen(Screen parent) {
        this(parent, "HOME");
    }

    public FeatureHubScreen(Screen parent, String initialPage) {
        super(Component.literal("ECO+ Feature Hub"));
        this.parent = parent;
        this.data = FeatureDataStore.get();
        this.page = switch (initialPage == null ? "HOME" : initialPage.toUpperCase(Locale.ROOT)) {
            case "STREAMER" -> Page.STREAMER;
            case "CHAT" -> Page.CHAT;
            case "EXTRAS" -> Page.EXTRAS;
            case "FARMING" -> Page.FARMING;
            default -> Page.HOME;
        };
    }

    @Override
    protected void init() {
        clearWidgets();
        primary = null;
        secondary = null;
        tertiary = null;
        fourth = null;
        fifth = null;
        sixth = null;
        panelWidth = Math.min(820, Math.max(280, width - 16));
        panelHeight = Math.min(560, Math.max(220, height - 16));
        verticalScale = Math.max(0.72f, Math.min(1.0f, (panelHeight - 110) / 420.0f));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        bodyTop = top + 88;
        bodyWidth = panelWidth - 48;

        addRenderableWidget(Button.builder(Component.literal("Economy"),
                b -> minecraft.setScreen(new EconomyScreen(this)))
                .bounds(left + panelWidth - 236, top + 12, 90, 20).build());

        // Compact navigation. The assistant action stays in the header,
        // so tabs never collide with it on narrow Minecraft GUI resolutions.
        addRenderableWidget(Button.builder(Component.literal("AI Assistant [J]"),
                b -> minecraft.setScreen(new AssistantScreen(null)))
                .bounds(left + panelWidth - 138, top + 12, 120, 20).build());

        String[] labels = {"Overview", "Streamer", "Chat", "Extras", "Farming"};
        Page[] pages = {Page.HOME, Page.STREAMER, Page.CHAT, Page.EXTRAS, Page.FARMING};
        int tabGap = 4;
        int tabWidth = Math.max(44, (panelWidth - 36 - tabGap * 4) / 5);
        int tabX = left + 18;
        for (int i = 0; i < labels.length; i++) {
            final Page target = pages[i];
            addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> navigate(target))
                    .bounds(tabX + i * (tabWidth + tabGap), top + 58, tabWidth, 18).build());
        }

        switch (page) {
            case HOME -> initHome();
            case STREAMER -> { addModuleToggle("Streamer tools", data.streamerEnabled, 0); initStreamer(); }
            case CHAT -> { addModuleToggle("Chat safety", data.chatSafetyEnabled, 1); initChat(); }
            case EXTRAS -> { addModuleToggle("Extras", data.extrasEnabled, 2); initExtras(); }
            case FARMING -> { addModuleToggle("Farming", data.farmingEnabled, 3); initFarming(); }
        }

        addRenderableWidget(Button.builder(Component.literal("Close"),
                b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 18).build());
    }

    private void navigate(Page next) {
        page = next;
        init();
    }

    private void addModuleToggle(String label, boolean enabled, int module) {
        addRenderableWidget(Button.builder(
                Component.literal(label + ": " + (enabled ? "ON" : "OFF")),
                button -> {
                    switch (module) {
                        case 0 -> data.streamerEnabled = !data.streamerEnabled;
                        case 1 -> data.chatSafetyEnabled = !data.chatSafetyEnabled;
                        case 2 -> data.extrasEnabled = !data.extrasEnabled;
                        case 3 -> data.farmingEnabled = !data.farmingEnabled;
                        default -> { }
                    }
                    save("Module preference updated.");
                    init();
                }).bounds(left + panelWidth - 150, top + 82, 132, 18).build());
    }

    private void initHome() {
        int gap = 8;
        int cardWidth = (bodyWidth - gap) / 2;
        int cardHeight = Math.max(54, Math.min(92, (panelHeight - 154) / 2));
        addCardButton("STREAMER TOOLS", "Auction tracking, giveaway roster and stream alerts",
                Page.STREAMER, left + 18, bodyTop, cardWidth, cardHeight);
        addCardButton("CHAT & SAFETY", "Local filters, message review and command warnings",
                Page.CHAT, left + 18 + cardWidth + gap, bodyTop, cardWidth, cardHeight);
        addCardButton("EXTRAS", "Tasks, reminders and precise stack calculator",
                Page.EXTRAS, left + 18, bodyTop + cardHeight + gap, cardWidth, cardHeight);
        addCardButton("FARMING", "Verified payout log, session totals and hourly rate",
                Page.FARMING, left + 18 + cardWidth + gap, bodyTop + cardHeight + gap,
                cardWidth, cardHeight);
    }

    private void addCardButton(String title, String description, Page target,
                               int x, int y, int w, int h) {
        addRenderableWidget(Button.builder(Component.literal("Open  →"), b -> navigate(target))
                .bounds(x + w - 88, y + h - 28, 76, 20).build());
    }

    private void initExtras() {
        if (!data.extrasEnabled) return;
        addInput("Add a task or reminder", bodyTop + sy(24), bodyWidth - 104);
        addRenderableWidget(Button.builder(Component.literal("Add task"), b -> {
            String value = value(primary);
            if (!value.isBlank()) {
                data.tasks.add(value);
                if (data.tasks.size() > 100) data.tasks.remove(0);
                save("Task added.");
                primary.setValue("");
                init();
            }
        }).bounds(left + panelWidth - 118, bodyTop + sy(24), 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Complete first task"), b -> {
            if (!data.tasks.isEmpty()) {
                data.tasks.remove(0);
                save("Task marked complete.");
                init();
            }
        }).bounds(left + 18, bodyTop + sy(50), 148, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear tasks"), b -> {
            data.tasks.clear();
            save("Task list cleared.");
            init();
        }).bounds(left + 174, bodyTop + sy(50), 100, 20).build());

        addInput("Number A", bodyTop + sy(190), Math.min(150, (bodyWidth - 28) / 2));
        addInput("Number B", bodyTop + sy(190), Math.min(150, (bodyWidth - 28) / 2));
        tertiary.setX(left + 18 + Math.min(164, (bodyWidth + 4) / 2));
        addRenderableWidget(Button.builder(Component.literal("Multiply"), b -> {
            try {
                BigDecimal a = new BigDecimal(value(secondary));
                BigDecimal d = new BigDecimal(value(tertiary));
                notice = "Exact result: " + dev.ecoplus.extras.CalculatorEngine.multiply(a, d).toPlainString();
            } catch (RuntimeException ex) {
                notice = "Enter two valid decimal numbers to calculate.";
            }
        }).bounds(left + 18, bodyTop + sy(226), 100, 20).build());
    }

    private void initChat() {
        if (!data.chatSafetyEnabled) return;
        addRenderableWidget(Button.builder(Component.literal("Chat filter: " + (data.chatFilterEnabled ? "ON" : "OFF")),
                b -> {
                    data.chatFilterEnabled = !data.chatFilterEnabled;
                    save("Chat filter preference updated.");
                    init();
                }).bounds(left + 18, bodyTop + sy(20), 190, 22).build());

        addInput("Add word or phrase to highlight", bodyTop + sy(50), bodyWidth - 104);
        addRenderableWidget(Button.builder(Component.literal("Add rule"), b -> {
            String value = value(primary).toLowerCase(Locale.ROOT);
            if (value.length() > 48) {
                notice = "Chat rules must be 48 characters or fewer.";
                return;
            }
            if (!value.isBlank() && !data.blockedWords.contains(value)) {
                data.blockedWords.add(value);
                save("Chat rule added.");
                primary.setValue("");
                init();
            }
        }).bounds(left + panelWidth - 118, bodyTop + sy(50), 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Clear all rules"), b -> {
            data.blockedWords.clear();
            save("Chat rules cleared.");
            init();
        }).bounds(left + 18, bodyTop + sy(92), 120, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Second chat: "
                        + (data.secondChatEnabled ? "ON" : "OFF")), b -> {
            data.secondChatEnabled = !data.secondChatEnabled;
            save(data.secondChatEnabled ? "Second chat capture enabled." : "Second chat capture disabled.");
            init();
        }).bounds(left + 18, bodyTop + sy(122), 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Clear chat history"), b -> {
            data.recentChatMessages.clear();
            save("Second chat history cleared.");
            init();
        }).bounds(left + 176, bodyTop + sy(122), 140, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Text format helper"), b ->
                minecraft.setScreen(new ColorCodeScreen(this)))
                .bounds(left + 18, bodyTop + sy(152), 150, 20).build());
    }

    private void initFarming() {
        if (!data.farmingEnabled) return;
        addRenderableWidget(Button.builder(Component.literal("Session: " + (data.farmingSessionActive ? "RUNNING" : "STOPPED")),
                b -> {
                    long now = System.currentTimeMillis();
                    if (data.farmingSessionActive) {
                        data.farmingElapsedMillis += Math.max(0, now - data.farmingStartedAtEpochMillis);
                        data.farmingSessionActive = false;
                        data.farmingStartedAtEpochMillis = 0;
                    } else {
                        data.farmingSessionActive = true;
                        data.farmingStartedAtEpochMillis = now;
                    }
                    save(data.farmingSessionActive ? "Farming session started." : "Farming session stopped.");
                    init();
                }).bounds(left + 18, bodyTop + sy(18), 190, 22).build());

        addInput("Verified payout amount", bodyTop + sy(50), (bodyWidth - 120) / 2);
        addInput("Items sold (whole number)", bodyTop + sy(82), (bodyWidth - 120) / 2);
        secondary.setX(left + 18 + (bodyWidth - 120) / 2 + 12);

        addRenderableWidget(Button.builder(Component.literal("Record verified payout"), b -> {
            try {
                BigDecimal amount = new BigDecimal(value(primary));
                long count = Long.parseLong(value(secondary));
                if (amount.signum() < 0 || count < 0) throw new NumberFormatException();
                data.farmingRevenue = data.farmingRevenue.add(amount);
                data.farmingLifetimeRevenue = data.farmingLifetimeRevenue.add(amount);
                data.farmingItems = Math.addExact(data.farmingItems, count);
                data.farmingPayoutCount++;
                save("Payout recorded. Values are user-verified.");
                primary.setValue("");
                secondary.setValue("");
                init();
            } catch (RuntimeException ex) {
                notice = "Enter a non-negative amount and whole-number item count.";
            }
        }).bounds(left + 18, bodyTop + sy(130), 190, 22).build());

        addRenderableWidget(Button.builder(Component.literal(data.minuteTestActive
                        ? "Cancel 60-second test" : "Start 60-second test"), b -> {
            data.toggleMinuteTest(System.currentTimeMillis());
            notice = data.minuteTestActive
                    ? "60-second test started. Only verified payout records count."
                    : "60-second test cancelled.";
            init();
        }).bounds(left + 18, bodyTop + sy(160), 190, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Reset session totals"), b -> {
            if (data.minuteTestActive) data.cancelMinuteTest();
            data.farmingRevenue = BigDecimal.ZERO;
            data.farmingItems = 0;
            data.farmingPayoutCount = 0;
            save("Session totals reset.");
            init();
        }).bounds(left + 220, bodyTop + sy(130), 160, 22).build());
    }

    private void initStreamer() {
        if (!data.streamerEnabled) return;
        addInput("Auction item name", bodyTop + sy(18), Math.min(180, (bodyWidth - 28) / 2));
        addInput("Starting bid / next bid", bodyTop + sy(50), Math.min(180, (bodyWidth - 28) / 2));
        secondary.setX(left + 18 + Math.min(210, (bodyWidth + 4) / 2));

        addRenderableWidget(Button.builder(Component.literal("Start auction"), b -> {
            String item = value(primary);
            try {
                BigDecimal bid = new BigDecimal(value(secondary));
                if (item.isBlank() || bid.signum() < 0 || data.auctionActive) throw new IllegalArgumentException();
                data.auctionItem = item;
                data.auctionCurrentBid = bid;
                data.auctionHighestBidder = "Starting bid";
                data.auctionActive = true;
                save("Local auction tracker started.");
                init();
            } catch (RuntimeException ex) {
                notice = "Enter an item and a non-negative starting bid. Finish the active auction first.";
            }
        }).bounds(left + 18, bodyTop + sy(82), 120, 22).build());

        addInput("Verified bidder name", bodyTop + sy(116), Math.min(180, (bodyWidth - 28) / 2));
        addInput("Verified bid amount", bodyTop + sy(148), Math.min(180, (bodyWidth - 28) / 2));
        tertiary.setX(left + 18 + Math.min(210, (bodyWidth + 4) / 2));
        addRenderableWidget(Button.builder(Component.literal("Record bid"), b -> {
            try {
                BigDecimal bid = new BigDecimal(value(fourth));
                if (!data.auctionActive || value(tertiary).isBlank()
                        || bid.compareTo(data.auctionCurrentBid) <= 0) throw new IllegalArgumentException();
                data.auctionCurrentBid = bid;
                data.auctionHighestBidder = value(tertiary);
                save("Bid recorded as manually verified.");
                tertiary.setValue("");
                fourth.setValue("");
                init();
            } catch (RuntimeException ex) {
                notice = "A bid must be verified, greater than the current bid, and linked to a bidder.";
            }
        }).bounds(left + 18, bodyTop + sy(180), 120, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Finish auction"), b -> {
            data.auctionActive = false;
            save("Auction tracker closed.");
            init();
        }).bounds(left + 150, bodyTop + sy(180), 130, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Giveaway: " + (data.giveawayOpen ? "OPEN" : "CLOSED")),
                b -> {
                    data.giveawayOpen = !data.giveawayOpen;
                    if (data.giveawayOpen) {
                        data.giveawayParticipants.clear();
                        data.giveawayWinner = "";
                    }
                    save("Free-entry participant roster updated.");
                    init();
                }).bounds(left + 18, bodyTop + sy(208), 190, 22).build());
        addInput("Participant name (free entry)", bodyTop + sy(240), Math.min(250, bodyWidth - 28));
        addRenderableWidget(Button.builder(Component.literal("Add participant"), b -> {
            String name = value(fifth);
            if (data.giveawayOpen && !name.isBlank()
                    && !data.giveawayParticipants.contains(name)) {
                data.giveawayParticipants.add(name);
                save("Participant added.");
                fifth.setValue("");
                init();
            } else {
                notice = "Open the giveaway and enter a unique participant name.";
            }
        }).bounds(left + 280, bodyTop + sy(240), 110, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Pick free-entry winner"), b -> {
            if (!data.giveawayOpen && !data.giveawayParticipants.isEmpty()) {
                int index = ThreadLocalRandom.current().nextInt(data.giveawayParticipants.size());
                data.giveawayWinner = data.giveawayParticipants.get(index);
                save("Free-entry giveaway winner selected.");
                init();
            } else {
                notice = "Close the giveaway and ensure it has at least one participant.";
            }
        }).bounds(left + 18, bodyTop + sy(272), 164, 20).build());

        addInput("Local stream alert message", bodyTop + sy(300), Math.min(250, bodyWidth - 28));
        addRenderableWidget(Button.builder(Component.literal("Create alert"), b -> {
            String alert = value(sixth);
            if (!alert.isBlank()) {
                data.recentAlerts.add(0, "STREAM ALERT: " + alert);
                while (data.recentAlerts.size() > 50) data.recentAlerts.remove(data.recentAlerts.size() - 1);
                save("Local stream alert created. No external service was contacted.");
                sixth.setValue("");
                init();
            } else {
                notice = "Enter a message for the local stream alert.";
            }
        }).bounds(left + 280, bodyTop + sy(300), 110, 20).build());
    }

    private void addInput(String hint, int y, int w) {
        EditBox box = addRenderableWidget(new EditBox(
                font, left + 18, y, Math.max(100, w), 20, Component.literal(hint)
        ));
        box.setMaxLength(120);
        box.setHint(Component.literal(hint));
        if (primary == null) primary = box;
        else if (secondary == null) secondary = box;
        else if (tertiary == null) tertiary = box;
        else if (fourth == null) fourth = box;
        else if (fifth == null) fifth = box;
        else sixth = box;
    }

    private String value(EditBox box) {
        return box == null ? "" : box.getValue().trim();
    }

    private void save(String message) {
        try {
            data.save();
            notice = message;
        } catch (RuntimeException exception) {
            notice = "Could not save local feature data.";
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.fill(left + 18, top + 48, left + panelWidth - 18, top + 49, BORDER);
        graphics.drawString(font, "ECO+  /  FEATURE HUB", left + 18, top + 16, TEXT);
        graphics.drawString(font, "A clean control center for your Minecraft tools", left + 18, top + 34, MUTED);
        graphics.drawString(font, pageTitle(), left + 20, top + 78, ACCENT);

        if (page == Page.HOME) {
            int gap = 12;
            int cardWidth = (bodyWidth - gap) / 2;
            int cardHeight = Math.max(54, Math.min(92, (panelHeight - 154) / 2));
            drawCard(graphics, left + 18, bodyTop, cardWidth, cardHeight, "STREAMER TOOLS",
                    data.streamerEnabled, "Auction log · free-entry roster · alerts");
            drawCard(graphics, left + 18 + cardWidth + gap, bodyTop, cardWidth, cardHeight,
                    "CHAT & SAFETY", data.chatSafetyEnabled, "Local word rules · safety reminders");
            drawCard(graphics, left + 18, bodyTop + cardHeight + gap, cardWidth, cardHeight,
                    "EXTRAS", data.extrasEnabled, "Tasks · reminders · calculator engine");
            drawCard(graphics, left + 18 + cardWidth + gap, bodyTop + cardHeight + gap,
                    cardWidth, cardHeight, "FARMING", data.farmingEnabled,
                    "Verified payouts · session totals");
        } else {
            renderPageDetails(graphics);
        }

        graphics.drawString(font, notice, left + 18, top + panelHeight - 14,
                notice.startsWith("Could not") || notice.startsWith("Enter") ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawCard(GuiGraphics graphics, int x, int y, int w, int h,
                          String title, boolean enabled, String subtitle) {
        graphics.fill(x, y, x + w, y + h, SURFACE);
        graphics.fill(x, y, x + 2, y + h, enabled ? ACCENT : BORDER);
        graphics.drawString(font, title, x + 12, y + 12, TEXT);
        graphics.drawString(font, enabled ? "ENABLED" : "DISABLED", x + w - 76, y + 12,
                enabled ? GOOD : MUTED);
        graphics.drawString(font, subtitle, x + 12, y + 34, MUTED);
    }

    private void renderPageDetails(GuiGraphics graphics) {
        int y = bodyTop + sy(2);
        switch (page) {
            case EXTRAS -> {
                drawLine(graphics, "TASKS", y);
                for (int i = 0; i < Math.min(4, data.tasks.size()); i++)
                    drawLine(graphics, "• " + data.tasks.get(i), y + 116 + i * 14);
                if (data.tasks.isEmpty()) drawLine(graphics, "No tasks yet. Add one above.", y + 116);
                drawLine(graphics, "Calculator engine: exact decimal arithmetic is available to ECO+ tools.", y + 88);
            }
            case CHAT -> {
                drawLine(graphics, "LOCAL CHAT FILTER RULES", y + 126);
                for (int i = 0; i < Math.min(5, data.blockedWords.size()); i++)
                    drawLine(graphics, "• " + data.blockedWords.get(i), y + 150 + i * 13);
                if (data.blockedWords.isEmpty()) drawLine(graphics, "No custom rules configured.", y + 150);
                drawLine(graphics, "Recent safety alerts", y + 224);
                for (int i = 0; i < Math.min(4, data.recentAlerts.size()); i++)
                    drawLine(graphics, data.recentAlerts.get(i), y + 244 + i * 13);
                drawLine(graphics, "Messages remain visible; rules create local alerts only.", y + 300);
                drawLine(graphics, "SECOND CHAT · " + (data.secondChatEnabled ? "CAPTURING" : "OFF"),
                        y + 322);
                int messageCount = Math.min(6, data.recentChatMessages.size());
                if (messageCount == 0) drawLine(graphics, "No captured messages yet.", y + 340);
                for (int i = 0; i < messageCount; i++) {
                    String line = data.recentChatMessages.get(i);
                    if (line.length() > 88) line = line.substring(0, 85) + "...";
                    drawLine(graphics, line, y + 340 + i * 13);
                }
            }
            case FARMING -> {
                drawLine(graphics, "SESSION TOTALS", y + 174);
                drawLine(graphics, "Verified revenue: " + data.farmingRevenue.toPlainString(), y + 198);
                drawLine(graphics, "Items recorded: " + data.farmingItems, y + 212);
                drawLine(graphics, "Payout events: " + data.farmingPayoutCount, y + 226);
                long elapsed = data.farmingElapsedMillis + (data.farmingSessionActive
                        ? Math.max(0, System.currentTimeMillis() - data.farmingStartedAtEpochMillis) : 0);
                String hourly = elapsed < 60000 ? "Collecting data"
                        : data.farmingRevenue.divide(BigDecimal.valueOf(elapsed / 3600000.0), 2, RoundingMode.HALF_UP).toPlainString();
                drawLine(graphics, "Session time: " + (elapsed / 60000) + " min · Revenue/hour: " + hourly, y + 242);
                drawLine(graphics, "Lifetime verified revenue: " + data.farmingLifetimeRevenue.toPlainString(), y + 258);
                String testState = data.minuteTestActive
                        ? "RUNNING · " + Math.max(0, 60 - (System.currentTimeMillis()
                                - data.minuteTestStartedAtEpochMillis) / 1000) + "s remaining"
                        : data.minuteTestResults.isEmpty() ? "No saved minute tests"
                                : "Latest: " + data.minuteTestResults.get(0);
                drawLine(graphics, "60-second test: " + testState, y + 274);
                drawLine(graphics, "Only manually verified payouts count. No automatic selling or clicking.", y + 290);
            }
            case STREAMER -> {
                if (panelWidth >= 700) {
                    int side = left + 430;
                    drawLineAt(graphics, "LIVE LOCAL TRACKERS", side, y + 8);
                    drawLineAt(graphics, data.auctionActive
                            ? data.auctionItem + " · bid " + data.auctionCurrentBid.toPlainString()
                            + " · " + data.auctionHighestBidder
                            : "No active auction.", side, y + 34);
                    drawLineAt(graphics, "FREE-ENTRY GIVEAWAY", side, y + 70);
                    drawLineAt(graphics, (data.giveawayOpen ? "Open" : "Closed") + " · "
                            + data.giveawayParticipants.size() + " participants", side, y + 94);
                    drawLineAt(graphics, "Winner: " + (data.giveawayWinner.isBlank() ? "Not selected" : data.giveawayWinner), side, y + 118);
                    drawLineAt(graphics, "Latest local alert:", side, y + 154);
                    drawLineAt(graphics, data.recentAlerts.isEmpty() ? "None" : data.recentAlerts.get(0), side, y + 174);
                }
            }
            default -> { }
        }
    }

    private void drawLine(GuiGraphics graphics, String text, int y) {
        graphics.drawString(font, text, left + 22, y, MUTED);
    }

    private void drawLineAt(GuiGraphics graphics, String text, int x, int y) {
        graphics.drawString(font, text, x, y, MUTED);
    }

    private String pageTitle() {
        return switch (page) {
            case HOME -> "YOUR MODULES";
            case STREAMER -> "STREAMER TOOLS";
            case CHAT -> "CHAT & SAFETY";
            case EXTRAS -> "EXTRAS";
            case FARMING -> "FARMING TRACKER";
        };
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
