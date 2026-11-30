package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.List;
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
    private String subSection = "tasks";
    private int left, top, panelWidth, panelHeight, bodyTop, bodyWidth;
    private float verticalScale = 1.0f;

    private int sy(int value) { return Math.round(value * verticalScale); }
    private EditBox primary, secondary, tertiary, fourth, fifth, sixth;
    private String notice = "Your settings and records stay on this device.";

    public FeatureHubScreen(Screen parent) {
        this(parent, "HOME", null);
    }

    public FeatureHubScreen(Screen parent, String initialPage) {
        this(parent, initialPage, null);
    }

    public FeatureHubScreen(Screen parent, String initialPage, String initialSubSection) {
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
        String defaultSection = switch (this.page) {
            case STREAMER -> "auction";
            case CHAT -> "rules";
            case EXTRAS -> "tasks";
            case FARMING -> "session";
            default -> "track";
        };
        String requestedSection = initialSubSection == null
                ? defaultSection : initialSubSection.toLowerCase(Locale.ROOT);
        this.subSection = switch (requestedSection) {
            case "auction", "giveaway", "alerts" -> this.page == Page.STREAMER
                    ? requestedSection : defaultSection;
            case "rules", "second", "warnings" -> this.page == Page.CHAT
                    ? requestedSection : defaultSection;
            case "tasks", "calculator" -> this.page == Page.EXTRAS
                    ? requestedSection : defaultSection;
            case "session", "track", "minute" -> this.page == Page.FARMING
                    ? requestedSection : defaultSection;
            default -> defaultSection;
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
        verticalScale = Math.max(0.50f, Math.min(1.0f, (panelHeight - 110) / 420.0f));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        bodyTop = top + switch (page) {
            case HOME -> 88;
            case FARMING -> 128;
            default -> 128;
        };
        bodyWidth = panelWidth - 48;
        initSubNavigation();

        addRenderableWidget(Button.builder(Component.literal("Economy"),
                b -> minecraft.setScreen(new EconomyScreen(this)))
                .bounds(left + panelWidth - 236, top + 12, 90, 20).build());

        // Compact navigation. The assistant action stays in the header,
        // so tabs never collide with it on narrow Minecraft GUI resolutions.
        addRenderableWidget(Button.builder(Component.literal("AI Assistant [J]"),
                b -> minecraft.setScreen(new AssistantScreen(null)))
                .bounds(left + panelWidth - 138, top + 12, 120, 20).build());

        String[] labels = panelWidth < 400
                ? new String[]{"Home", "Stream", "Chat", "Extras", "Farm"}
                : new String[]{"Overview", "Streamer", "Chat", "Extras", "Farming"};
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
        subSection = switch (next) {
            case STREAMER -> "auction";
            case CHAT -> "rules";
            case EXTRAS -> "tasks";
            case FARMING -> "session";
            default -> "track";
        };
        init();
    }

    private void initSubNavigation() {
        String[] labels = switch (page) {
            case STREAMER -> new String[]{"Auction", "Giveaway", "Alerts"};
            case CHAT -> new String[]{"Rules", "Second chat", "Warnings"};
            case EXTRAS -> new String[]{"To-do", "Calculator"};
            case FARMING -> new String[]{"Session", "Minute test"};
            default -> new String[0];
        };
        String[] ids = switch (page) {
            case STREAMER -> new String[]{"auction", "giveaway", "alerts"};
            case CHAT -> new String[]{"rules", "second", "warnings"};
            case EXTRAS -> new String[]{"tasks", "calculator"};
            case FARMING -> new String[]{"session", "minute"};
            default -> new String[0];
        };
        if (labels.length == 0) return;
        int gap = 4;
        int buttonWidth = (panelWidth - 36 - gap * (labels.length - 1)) / labels.length;
        for (int i = 0; i < labels.length; i++) {
            final String target = ids[i];
            addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> {
                subSection = target;
                init();
            }).bounds(left + 18 + i * (buttonWidth + gap), top + 104,
                    buttonWidth, 18).build());
        }
    }

    private void addModuleToggle(String label, boolean enabled, int module) {
        addRenderableWidget(Button.builder(
                Component.literal(label + ": " + (enabled ? "ON" : "OFF")),
                button -> {
                    switch (module) {
                        case 0 -> data.streamerEnabled = !data.streamerEnabled;
                        case 1 -> data.chatSafetyEnabled = !data.chatSafetyEnabled;
                        case 2 -> data.extrasEnabled = !data.extrasEnabled;
                        case 3 -> {
                            boolean turningOff = data.farmingEnabled;
                            data.farmingEnabled = !data.farmingEnabled;
                            if (turningOff) {
                                long now = System.currentTimeMillis();
                                if (data.farmingSessionActive) {
                                    data.farmingElapsedMillis += Math.max(0, now - data.farmingStartedAtEpochMillis);
                                    data.farmingSessionActive = false;
                                    data.farmingStartedAtEpochMillis = 0;
                                }
                                if (data.minuteTestActive) data.cancelMinuteTest();
                            }
                        }
                        default -> { }
                    }
                    save("Module preference updated.");
                    init();
                }).bounds(left + panelWidth - 150, top + 82, 132, 18).build());
    }

    private void initHome() {
        int gap = 8;
        int cardWidth = (bodyWidth - gap) / 2;
        int cardHeight = Math.max(42, Math.min(92, (panelHeight - 166) / 2));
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
        addRenderableWidget(Button.builder(Component.literal("Open"), b -> navigate(target))
                .bounds(x + w - 60, y + h - 18, 52, 14).build());
    }

    private void initExtras() {
        if (!data.extrasEnabled) {
            notice = "Extras are disabled. Turn the Extras module back on to use these tools.";
            return;
        }
        if (subSection.equals("calculator")) {
            if (!data.isFeatureEnabled("quick-calculator")) {
                notice = "Quick Calculator is disabled. Right-click its tile in the directory to enable it.";
                return;
            }
            int half = Math.max(100, (bodyWidth - 28) / 2);
            addInput("Number A", bodyTop, half);
            addInput("Number B", bodyTop, half);
            tertiary.setX(left + 18 + half + 10);
            String[] operations = {"Add", "Subtract", "Multiply", "Divide"};
            int operationGap = 4;
            int operationWidth = Math.max(50, (bodyWidth - operationGap * 3) / 4);
            for (int i = 0; i < operations.length; i++) {
                final String operation = operations[i];
                addRenderableWidget(Button.builder(Component.literal(operation),
                        b -> calculateQuick(operation))
                        .bounds(left + 18 + i * (operationWidth + operationGap),
                                bodyTop + sy(26), operationWidth, 18).build());
            }
            return;
        }

        if (!data.isFeatureEnabled("to-do-list")) {
            notice = "To-do List is disabled. Right-click its tile in the directory to enable it.";
            return;
        }
        addInput("Add a task", bodyTop, bodyWidth - 104);
        addRenderableWidget(Button.builder(Component.literal("Add task"), b -> {
            String task = value(primary);
            if (!task.isBlank()) {
                data.tasks.add(task);
                if (data.tasks.size() > 100) data.tasks.remove(0);
                save("Task added.");
                primary.setValue("");
                init();
            }
        }).bounds(left + panelWidth - 118, bodyTop, 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Complete first"), b -> {
            if (!data.tasks.isEmpty()) {
                data.tasks.remove(0);
                save("First task completed.");
                init();
            }
        }).bounds(left + 18, bodyTop + sy(28), 122, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Clear tasks"), b -> {
            data.tasks.clear();
            save("Task list cleared.");
            init();
        }).bounds(left + 146, bodyTop + sy(28), 100, 18).build());
    }

    private void calculateQuick(String operation) {
        try {
            BigDecimal a = new BigDecimal(value(secondary));
            BigDecimal b = new BigDecimal(value(tertiary));
            BigDecimal result = switch (operation) {
                case "Add" -> dev.ecoplus.extras.CalculatorEngine.add(a, b);
                case "Subtract" -> dev.ecoplus.extras.CalculatorEngine.subtract(a, b);
                case "Multiply" -> dev.ecoplus.extras.CalculatorEngine.multiply(a, b);
                case "Divide" -> dev.ecoplus.extras.CalculatorEngine.divide(a, b, 8);
                default -> throw new IllegalArgumentException("Unsupported operation.");
            };
            notice = "Exact result: " + result.stripTrailingZeros().toPlainString();
        } catch (ArithmeticException ex) {
            notice = "Cannot divide by zero.";
        } catch (RuntimeException ex) {
            notice = "Enter two valid decimal numbers.";
        }
    }

    private void initChat() {
        if (!data.chatSafetyEnabled) {
            notice = "Chat & Safety is disabled. Turn the module back on to use these tools.";
            return;
        }
        if (subSection.equals("warnings")) {
            boolean enabled = data.isFeatureEnabled("tpa-payment-warnings");
            addRenderableWidget(Button.builder(Component.literal("Outgoing command warnings: "
                            + (enabled ? "ON" : "OFF")), b -> {
                data.setFeatureEnabled("tpa-payment-warnings", !data.isFeatureEnabled("tpa-payment-warnings"));
                notice = "Outgoing TPA and payment warnings updated.";
                init();
            }).bounds(left + 18, bodyTop, Math.min(250, bodyWidth), 20).build());
            addRenderableWidget(Button.builder(Component.literal("Clear safety alerts"), b -> {
                data.recentAlerts.removeIf(alert -> alert != null && alert.startsWith("SAFETY:"));
                save("Safety alerts cleared.");
                init();
            }).bounds(left + 18, bodyTop + sy(28), 140, 18).build());
            return;
        }

        if (subSection.equals("second")) {
            if (!data.isFeatureEnabled("second-chat-panel")) {
                notice = "Second Chat is disabled. Right-click its tile in the directory to enable it.";
                return;
            }
            addRenderableWidget(Button.builder(Component.literal("Second chat: "
                            + (data.secondChatEnabled ? "ON" : "OFF")), b -> {
                data.secondChatEnabled = !data.secondChatEnabled;
                save(data.secondChatEnabled ? "Second chat capture enabled." : "Second chat capture disabled.");
                init();
            }).bounds(left + 18, bodyTop, Math.min(150, bodyWidth - 8), 20).build());
            addRenderableWidget(Button.builder(Component.literal("Clear history"), b -> {
                data.recentChatMessages.clear();
                save("Second chat history cleared.");
                init();
            }).bounds(left + Math.min(174, panelWidth - 116), bodyTop, 98, 20).build());
            return;
        }

        boolean alertsEnabled = data.isFeatureEnabled("phrase-alerts");
        boolean hideEnabled = data.isFeatureEnabled("ad-phrase-filter");
        if (!alertsEnabled && !hideEnabled) {
            notice = "Phrase Alerts and Ad Phrase Filter are both disabled in the module directory.";
            return;
        }
        if (alertsEnabled) {
            addRenderableWidget(Button.builder(Component.literal("Phrase alerts: "
                            + (data.chatFilterEnabled ? "ON" : "OFF")), b -> {
                data.chatFilterEnabled = !data.chatFilterEnabled;
                save("Phrase alert preference updated.");
                init();
            }).bounds(left + 18, bodyTop, 160, 20).build());
        }

        addInput("Word or phrase to highlight / hide", bodyTop + sy(26), bodyWidth - 104);
        addRenderableWidget(Button.builder(Component.literal("Add rule"), b -> {
            String rule = value(primary).toLowerCase(Locale.ROOT);
            if (rule.length() > 48) {
                notice = "Chat rules must be 48 characters or fewer.";
                return;
            }
            if (!rule.isBlank() && !data.blockedWords.contains(rule)) {
                data.blockedWords.add(rule);
                save("Chat rule added.");
                primary.setValue("");
                init();
            }
        }).bounds(left + panelWidth - 118, bodyTop + sy(26), 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Clear rules"), b -> {
            data.blockedWords.clear();
            save("Custom chat rules cleared.");
            init();
        }).bounds(left + 18, bodyTop + sy(52), 120, 18).build());

        if (data.isFeatureEnabled("colour-code-editor")) {
            addRenderableWidget(Button.builder(Component.literal("Text format helper"), b ->
                    minecraft.setScreen(new ColorCodeScreen(this)))
                    .bounds(left + 146, bodyTop + sy(52),
                            Math.max(96, panelWidth - 164), 18).build());
        }

        if (hideEnabled) {
            addRenderableWidget(Button.builder(Component.literal("Hide matched lines: "
                            + (data.chatHideMatchesEnabled ? "ON" : "OFF")), b -> {
                data.chatHideMatchesEnabled = !data.chatHideMatchesEnabled;
                save(data.chatHideMatchesEnabled
                        ? "Custom phrase matches will be hidden from local chat."
                        : "Custom phrase matches will remain visible.");
                init();
            }).bounds(left + 18, bodyTop + sy(78), 160, 18).build());
        }
    }

    private void initFarming() {
        if (!data.farmingEnabled) {
            notice = "Farming is disabled. Turn the module back on to use these tools.";
            return;
        }
        if (subSection.equals("minute")) {
            if (!data.isFeatureEnabled("minute-test")) {
                notice = "Minute Test is disabled. Right-click its tile in the directory to enable it.";
                return;
            }
            initMinuteTestSection();
            return;
        }
        if (!data.isFeatureEnabled("session-statistics")) {
            notice = "Session Statistics is disabled. Right-click its tile in the directory to enable it.";
            return;
        }
        initFarmingSessionSection();
    }

    private void initFarmingSessionSection() {
        addRenderableWidget(Button.builder(Component.literal("Session: "
                        + (data.farmingSessionActive ? "RUNNING" : "STOPPED")), b -> {
            long now = System.currentTimeMillis();
            data.tickMinuteTest(now);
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
        }).bounds(left + 18, bodyTop, 170, 20).build());

        int half = Math.max(100, (bodyWidth - 28) / 2);
        addInput("Verified payout", bodyTop + sy(26), half);
        addInput("Items sold", bodyTop + sy(26), half);
        secondary.setX(left + 18 + half + 10);

        addRenderableWidget(Button.builder(Component.literal("Record payout"), b -> {
            try {
                BigDecimal amount = new BigDecimal(value(primary));
                long count = Long.parseLong(value(secondary));
                if (amount.signum() < 0 || count < 0) throw new NumberFormatException();
                data.recordVerifiedPayout(amount, count, System.currentTimeMillis());
                notice = "Payout recorded. Values are user-verified.";
                init();
            } catch (RuntimeException ex) {
                notice = "Enter a non-negative payout and whole-number item count.";
            }
        }).bounds(left + 18, bodyTop + sy(52), 130, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Reset session"), b -> {
            if (data.minuteTestActive) data.cancelMinuteTest();
            data.farmingRevenue = BigDecimal.ZERO;
            data.farmingItems = 0;
            data.farmingPayoutCount = 0;
            data.farmingElapsedMillis = 0;
            data.farmingSessionActive = false;
            data.farmingStartedAtEpochMillis = 0;
            save("Current session reset. Lifetime and 24-hour payout history were kept.");
            init();
        }).bounds(left + 154, bodyTop + sy(52), 130, 18).build());
    }

    private void initMinuteTestSection() {
        addRenderableWidget(Button.builder(Component.literal(data.minuteTestActive
                        ? "Cancel minute test" : "Start minute test"), b -> {
            if (!data.minuteTestActive && !data.farmingSessionActive) {
                notice = "Start a farming session on Session Stats before starting this test.";
                return;
            }
            data.toggleMinuteTest(System.currentTimeMillis());
            notice = data.minuteTestActive ? "The sample counts only while the farming session is running."
                    : "Minute test cancelled.";
            init();
        }).bounds(left + 18, bodyTop, 180, 20).build());
        if (data.minuteTestActive && !data.farmingSessionActive) {
            addRenderableWidget(Button.builder(Component.literal("Start farming session"), b -> {
                data.farmingSessionActive = true;
                data.farmingStartedAtEpochMillis = System.currentTimeMillis();
                data.save();
                init();
            }).bounds(left + 206, bodyTop, 170, 20).build());
        }
    }

    private void initStreamer() {
        if (!data.streamerEnabled) {
            notice = "Streamer tools are disabled. Turn the module back on to use these tools.";
            return;
        }
        String key = switch (subSection) {
            case "giveaway" -> "giveaway-roster";
            case "alerts" -> "stream-alerts";
            default -> "auction-tracker";
        };
        if (!data.isFeatureEnabled(key)) {
            notice = "This Streamer tool is disabled. Right-click its tile in the directory to enable it.";
            return;
        }
        switch (subSection) {
            case "giveaway" -> initGiveawaySection();
            case "alerts" -> initStreamerAlertsSection();
            default -> initAuctionSection();
        }
    }

    private void initAuctionSection() {
        int half = Math.max(100, (bodyWidth - 28) / 2);
        addInput("Auction item", bodyTop, half);
        addInput("Starting bid", bodyTop, half);
        secondary.setX(left + 18 + half + 10);

        addRenderableWidget(Button.builder(Component.literal("Start auction"), b -> {
            try {
                String item = value(primary);
                BigDecimal bid = new BigDecimal(value(secondary));
                if (item.isBlank() || bid.signum() < 0 || data.auctionActive) {
                    throw new IllegalArgumentException();
                }
                data.auctionItem = item;
                data.auctionCurrentBid = bid;
                data.auctionHighestBidder = "Starting bid";
                data.auctionStartedAtEpochMillis = System.currentTimeMillis();
                data.auctionBids.clear();
                data.auctionActive = true;
                save("Local auction tracker started.");
                init();
            } catch (RuntimeException ex) {
                notice = "Enter an item and a valid starting bid; close any active auction first.";
            }
        }).bounds(left + 18, bodyTop + sy(26), 124, 18).build());

        addInput("Verified bidder", bodyTop + sy(52), half);
        addInput("Verified bid", bodyTop + sy(52), half);
        fourth.setX(left + 18 + half + 10);
        addRenderableWidget(Button.builder(Component.literal("Record bid"), b -> {
            try {
                BigDecimal bid = new BigDecimal(value(fourth));
                if (!data.auctionActive || value(tertiary).isBlank()
                        || bid.compareTo(data.auctionCurrentBid) <= 0) {
                    throw new IllegalArgumentException();
                }
                String bidder = value(tertiary).replace("|", "/");
                data.auctionCurrentBid = bid;
                data.auctionHighestBidder = bidder;
                data.auctionBids.add(0, System.currentTimeMillis() + "|" + bidder + "|" + bid.toPlainString());
                while (data.auctionBids.size() > 100) data.auctionBids.remove(data.auctionBids.size() - 1);
                save("Bid recorded as manually verified.");
                tertiary.setValue("");
                fourth.setValue("");
                init();
            } catch (RuntimeException ex) {
                notice = "A verified bid must exceed the current bid and include a bidder name.";
            }
        }).bounds(left + 18, bodyTop + sy(78), 124, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Finish auction"), b -> {
            data.auctionActive = false;
            save("Auction tracker closed.");
            init();
        }).bounds(left + 150, bodyTop + sy(78), 130, 18).build());
    }

    private void initGiveawaySection() {
        addRenderableWidget(Button.builder(Component.literal("Giveaway: "
                        + (data.giveawayOpen ? "OPEN" : "CLOSED")), b -> {
            data.giveawayOpen = !data.giveawayOpen;
            if (data.giveawayOpen) {
                data.giveawayParticipants.clear();
                data.giveawayWinner = "";
            }
            save("Free-entry participant roster updated.");
            init();
        }).bounds(left + 18, bodyTop, 180, 20).build());

        addInput("Participant name (free entry)", bodyTop + sy(28), bodyWidth - 128);
        addRenderableWidget(Button.builder(Component.literal("Add"), b -> {
            String name = value(primary);
            if (data.giveawayOpen && !name.isBlank()
                    && !data.giveawayParticipants.contains(name)) {
                data.giveawayParticipants.add(name);
                save("Participant added.");
                primary.setValue("");
                init();
            } else {
                notice = "Open the giveaway and enter a unique participant name.";
            }
        }).bounds(left + panelWidth - 118, bodyTop + sy(28), 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Pick free-entry winner"), b -> {
            if (!data.giveawayOpen && !data.giveawayParticipants.isEmpty()) {
                int index = ThreadLocalRandom.current().nextInt(data.giveawayParticipants.size());
                data.giveawayWinner = data.giveawayParticipants.get(index);
                save("Free-entry giveaway winner selected.");
                init();
            } else {
                notice = "Close the giveaway and ensure it has at least one participant.";
            }
        }).bounds(left + 18, bodyTop + sy(54), 164, 18).build());
    }

    private void initStreamerAlertsSection() {
        addInput("Local stream alert message", bodyTop, bodyWidth - 128);
        addRenderableWidget(Button.builder(Component.literal("Create alert"), b -> {
            String alert = value(primary);
            if (!alert.isBlank()) {
                data.recentAlerts.add(0, "STREAM ALERT: " + alert);
                while (data.recentAlerts.size() > 50)
                    data.recentAlerts.remove(data.recentAlerts.size() - 1);
                save("Local stream alert created. No external service was contacted.");
                primary.setValue("");
                init();
            } else {
                notice = "Enter a message for the local stream alert.";
            }
        }).bounds(left + panelWidth - 118, bodyTop, 100, 20).build());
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
            int gap = 8;
            int cardWidth = (bodyWidth - gap) / 2;
            int cardHeight = Math.max(42, Math.min(92, (panelHeight - 166) / 2));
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
        String safeTitle = fitCardText(title, w - 24);
        graphics.drawString(font, safeTitle, x + 12, y + 8, TEXT);
        if (h >= 58) {
            graphics.drawString(font, fitCardText(subtitle, w - 24), x + 12, y + 27, MUTED);
            graphics.drawString(font, enabled ? "ENABLED" : "DISABLED",
                    x + w - 76, y + 43, enabled ? GOOD : MUTED);
        } else {
            graphics.drawString(font, enabled ? "ON" : "OFF",
                    x + 12, y + 25, enabled ? GOOD : MUTED);
        }
    }

    private String fitCardText(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String shortened = value;
        while (shortened.length() > 3 && font.width(shortened + "...") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened + "...";
    }

    private void renderPageDetails(GuiGraphics graphics) {
        int y = bodyTop + sy(2);
        switch (page) {
            case EXTRAS -> {
                if (subSection.equals("calculator")) {
                    drawLine(graphics, "EXACT DECIMAL CALCULATOR", y + sy(52));
                    drawLine(graphics, "Enter two numbers above and select Multiply.", y + sy(70));
                    drawLine(graphics, "Result appears in the notice line below.", y + sy(86));
                } else {
                    drawLine(graphics, "TASKS · " + data.tasks.size(), y + sy(48));
                    int available = Math.max(0, Math.min(5, (panelHeight - 238) / 14));
                    if (available == 0) drawLine(graphics, "Open a taller window to view tasks.", y + sy(66));
                    if (data.tasks.isEmpty()) drawLine(graphics, "No tasks yet. Add a task above.", y + sy(66));
                    for (int i = 0; i < Math.min(available, data.tasks.size()); i++) {
                        String task = data.tasks.get(i);
                        if (task.length() > 68) task = task.substring(0, 65) + "...";
                        drawLine(graphics, "• " + task, y + sy(66 + i * 14));
                    }
                }
            }
            case CHAT -> {
                if (subSection.equals("warnings")) {
                    boolean enabled = data.isFeatureEnabled("tpa-payment-warnings");
                    drawLine(graphics, "OUTGOING COMMAND WARNINGS · " + (enabled ? "ON" : "OFF"), y + sy(28));
                    drawLine(graphics, "Warns when you type recognised TPA or payment commands.", y + sy(46));
                    drawLine(graphics, "ECO+ never blocks, edits or sends the command.", y + sy(60));
                    List<String> safetyAlerts = data.recentAlerts.stream()
                            .filter(alert -> alert != null && alert.startsWith("SAFETY:"))
                            .limit(6).toList();
                    drawLine(graphics, "RECENT WARNINGS · " + safetyAlerts.size(), y + sy(84));
                    if (safetyAlerts.isEmpty()) drawLine(graphics, "No recent safety warnings.", y + sy(102));
                    for (int i = 0; i < safetyAlerts.size(); i++) {
                        String line = safetyAlerts.get(i);
                        if (line.length() > 76) line = line.substring(0, 73) + "...";
                        drawLine(graphics, line, y + sy(102 + i * 14));
                    }
                } else if (subSection.equals("second")) {
                    drawLine(graphics, "SECOND CHAT · " + (data.secondChatEnabled ? "CAPTURING" : "OFF"),
                            y + sy(28));
                    int available = Math.max(0, Math.min(6, (panelHeight - 226) / 13));
                    if (available == 0) drawLine(graphics, "Open a taller window to view message history.", y + sy(46));
                    if (data.recentChatMessages.isEmpty())
                        drawLine(graphics, "No captured messages yet.", y + sy(46));
                    for (int i = 0; i < Math.min(available, data.recentChatMessages.size()); i++) {
                        String line = data.recentChatMessages.get(i);
                        if (line.length() > 76) line = line.substring(0, 73) + "...";
                        drawLine(graphics, line, y + sy(46 + i * 13));
                    }
                } else {
                    drawLine(graphics, "CUSTOM RULES · " + data.blockedWords.size(), y + sy(112));
                    drawLine(graphics, "Phrase alerts: " + (data.chatFilterEnabled ? "ON" : "OFF")
                                    + " · Hide matches: " + (data.chatHideMatchesEnabled ? "ON" : "OFF"),
                            y + sy(128));
                    int available = Math.max(0, Math.min(4, (panelHeight - 300) / 13));
                    if (data.blockedWords.isEmpty()) {
                        drawLine(graphics, "Add your first phrase above.", y + sy(146));
                    } else {
                        for (int i = 0; i < Math.min(available, data.blockedWords.size()); i++) {
                            drawLine(graphics, "• " + data.blockedWords.get(i), y + sy(146 + i * 13));
                        }
                    }
                    if (panelHeight >= 420) {
                        String alert = data.recentAlerts.isEmpty() ? "None" : data.recentAlerts.get(0);
                        if (alert.length() > 72) alert = alert.substring(0, 69) + "...";
                        drawLine(graphics, "Latest local alert: " + alert, y + sy(206));
                    }
                }
            }
            case FARMING -> {
                if (subSection.equals("minute")) {
                    drawLine(graphics, "60-SECOND ACTIVE-TIME TEST", y + sy(48));
                    drawLine(graphics, data.farmingSessionActive ? "Farming session is running."
                            : "Start the farming session before sampling.", y + sy(66));
                    String status = data.minuteTestActive
                            ? "RUNNING · " + Math.max(0, 60 - data.minuteTestAccumulatedMillis / 1000)
                                    + " active seconds remaining"
                            : "Stopped";
                    drawLine(graphics, "Status: " + status, y + sy(84));
                    if (data.minuteTestResults.isEmpty()) {
                        drawLine(graphics, "No samples recorded yet.", y + sy(102));
                    } else {
                        drawLine(graphics, "LATEST SAMPLES", y + sy(104));
                        int visible = Math.max(0, Math.min(5, (panelHeight - 260) / 14));
                        for (int i = 0; i < Math.min(visible, data.minuteTestResults.size()); i++) {
                            String sample = data.minuteTestResults.get(i);
                            if (sample.length() > 80) sample = sample.substring(0, 77) + "...";
                            drawLine(graphics, sample, y + sy(122 + i * 14));
                        }
                    }
                } else {
                    long elapsed = data.farmingElapsedMillis + (data.farmingSessionActive
                            ? Math.max(0, System.currentTimeMillis() - data.farmingStartedAtEpochMillis) : 0);
                    String hourly = elapsed < 60000 ? "collecting"
                            : data.farmingRevenue.divide(BigDecimal.valueOf(elapsed / 3600000.0),
                                    2, RoundingMode.HALF_UP).toPlainString();
                    drawLine(graphics, "Verified revenue: " + data.farmingRevenue.toPlainString()
                            + " · Items: " + data.farmingItems, y + sy(104));
                    drawLine(graphics, "Session: " + (elapsed / 60000) + " min · Per hour: " + hourly
                            + " · Lifetime: " + data.farmingLifetimeRevenue.toPlainString(), y + sy(118));
                    drawLine(graphics, "Last 24h: "
                            + data.farmingRevenueLast24Hours(System.currentTimeMillis()).toPlainString()
                            + " · Items: " + data.farmingItemsLast24Hours(System.currentTimeMillis()), y + sy(132));
                }
            }
            case STREAMER -> {
                switch (subSection) {
                    case "giveaway" -> {
                        drawLine(graphics, "FREE-ENTRY PARTICIPANTS", y + sy(48));
                        drawLine(graphics, (data.giveawayOpen ? "Open" : "Closed") + " · "
                                + data.giveawayParticipants.size() + " participants", y + sy(64));
                        drawLine(graphics, "Winner: "
                                + (data.giveawayWinner.isBlank() ? "Not selected" : data.giveawayWinner),
                                y + sy(80));
                    }
                    case "alerts" -> {
                        drawLine(graphics, "LATEST LOCAL ALERTS", y + sy(48));
                        int available = Math.max(0, Math.min(5, (panelHeight - 230) / 13));
                        for (int i = 0; i < Math.min(available, data.recentAlerts.size()); i++) {
                            String alert = data.recentAlerts.get(i);
                            if (alert.length() > 76) alert = alert.substring(0, 73) + "...";
                            drawLine(graphics, alert, y + sy(66 + i * 13));
                        }
                        if (data.recentAlerts.isEmpty())
                            drawLine(graphics, "No alerts saved yet.", y + sy(66));
                    }
                    default -> {
                        drawLine(graphics, "LIVE AUCTION", y + sy(82));
                        drawLine(graphics, data.auctionActive
                                ? data.auctionItem + " · " + data.auctionCurrentBid.toPlainString()
                                    + " · " + data.auctionHighestBidder
                                : "No active auction.", y + sy(98));
                    }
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
