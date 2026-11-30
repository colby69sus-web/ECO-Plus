package dev.ecoplus.screens;

import dev.ecoplus.economy.EconomyWorkspace;
import dev.ecoplus.config.AssistantConfig;
import dev.ecoplus.integration.DonutMarketQuery;
import dev.ecoplus.integration.DonutSmpApiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/** Economy workspace for sourced price records, comparison, calculators and inventory valuation. */
public final class EconomyScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int SURFACE = 0xFF141F2B;
    private static final int BORDER = 0xFF29394A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARN = 0xFFFFC779;

    private enum Page { MARKET, DATABASE, HISTORY, PROFIT, BULK, QUICK, INVENTORY, ALERTS, COMPARISON }
    private final Screen parent;
    private final String initialSearch;
    private final EconomyWorkspace workspace = EconomyWorkspace.get();
    private Page page = Page.MARKET;
    private int left, top, panelWidth, panelHeight;
    private int historyScroll = 0;
    private float verticalScale = 1.0f;

    private int sy(int value) {
        return Math.round(value * verticalScale);
    }
    private EditBox[] fields = new EditBox[7];
    private String notice = "Prices are local records unless a verified server source is shown.";
    private String comparisonItem = "";
    private boolean showComparison;
    private boolean fetchingMarket;
    private EconomyWorkspace.InventoryResult inventoryResult;
    private List<EconomyWorkspace.Quote> comparisonQuotes = List.of();
    private String comparisonSearch = "";

    public EconomyScreen(Screen parent) {
        this(parent, "market", "");
    }

    public EconomyScreen(Screen parent, String initialPage) {
        this(parent, initialPage, "");
    }

    public EconomyScreen(Screen parent, String initialPage, String initialSearch) {
        super(Component.literal("ECO+ Economy"));
        this.parent = parent;
        this.initialSearch = initialSearch == null ? "" : initialSearch;
        this.page = switch (initialPage == null ? "market" : initialPage.toLowerCase(Locale.ROOT)) {
            case "calculator", "profit" -> Page.PROFIT;
            case "bulk" -> Page.BULK;
            case "quick" -> Page.QUICK;
            case "inventory" -> Page.INVENTORY;
            case "alerts" -> Page.ALERTS;
            case "comparison" -> Page.COMPARISON;
            case "database" -> Page.DATABASE;
            case "history" -> Page.HISTORY;
            default -> Page.MARKET;
        };
    }

    @Override
    protected void init() {
        clearWidgets();
        fields = new EditBox[7];
        panelWidth = Math.min(760, Math.max(280, width - 16));
        panelHeight = Math.min(500, Math.max(220, height - 16));
        verticalScale = Math.max(0.55f, Math.min(1.0f, (panelHeight - 90) / 300.0f));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        String[] navLabels = {"Market", "Items", "Profit", "Bulk", "Value"};
        Page[] navPages = {Page.MARKET, Page.DATABASE, Page.PROFIT, Page.BULK, Page.INVENTORY};
        int navGap = 4;
        int navWidth = (panelWidth - 32 - navGap * 4) / 5;
        for (int index = 0; index < navLabels.length; index++) {
            final Page target = navPages[index];
            addRenderableWidget(Button.builder(Component.literal(navLabels[index]), b -> open(target))
                    .bounds(left + 16 + index * (navWidth + navGap), top + 48, navWidth, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 76, top + panelHeight - 26, 60, 18).build());

        if (!isPageFeatureEnabled()) {
            notice = pageDisabledMessage();
            return;
        }
        switch (page) {
            case MARKET -> initMarket();
            case DATABASE, HISTORY -> initHistory();
            case PROFIT -> initProfitCalculator();
            case BULK -> initBulkCalculator();
            case QUICK -> initQuickCalculator();
            case INVENTORY -> initInventory();
            case ALERTS -> initAlerts();
            case COMPARISON -> initComparison();
        }
    }

    private void open(Page next) {
        page = next;
        init();
    }

    private String requiredFeatureKey() {
        return switch (page) {
            case MARKET -> initialSearch.equalsIgnoreCase("spawner") ? "spawner-prices" : "market-prices";
            case DATABASE -> "item-database";
            case HISTORY -> "market-history";
            case PROFIT -> "profit-calculator";
            case BULK -> "stack-bulk-calculator";
            case QUICK -> "quick-calculator";
            case INVENTORY -> "inventory-value";
            case ALERTS -> "price-pings";
            case COMPARISON -> "shop-comparison";
        };
    }

    private boolean isPageFeatureEnabled() {
        var data = dev.ecoplus.features.FeatureDataStore.get();
        if (page == Page.MARKET && initialSearch.equalsIgnoreCase("spawner")) {
            return data.isFeatureEnabled("spawner-prices");
        }
        return data.isFeatureEnabled(requiredFeatureKey());
    }

    private String pageDisabledMessage() {
        return switch (page) {
            case MARKET -> "Market Prices is disabled in the feature directory.";
            case DATABASE -> "Item Database is disabled in the feature directory.";
            case HISTORY -> "Market History is disabled in the feature directory.";
            case PROFIT -> "Profit Calculator is disabled in the feature directory.";
            case BULK -> "Stack & Bulk Calculator is disabled in the feature directory.";
            case QUICK -> "Quick Calculator is disabled in the feature directory.";
            case INVENTORY -> "Inventory Value is disabled in the feature directory.";
            case ALERTS -> "Price Pings is disabled in the feature directory.";
            case COMPARISON -> "Shop Comparison is disabled in the feature directory.";
        };
    }

    private void initMarket() {
        addField(0, "Item ID (e.g. minecraft:diamond)", 78, panelWidth - 36);
        addField(1, "Display name", 108, panelWidth - 36);
        addField(2, "Shop / source name", 138, panelWidth - 36);
        addField(3, "Total price", 168, Math.max(100, (panelWidth - 48) / 2));
        addField(4, "Quantity", 168, Math.max(100, (panelWidth - 48) / 2));
        fields[4].setX(left + panelWidth / 2 + 2);
        addField(5, "Source detail (manual / official API)", 198, panelWidth - 36);
        addRenderableWidget(Button.builder(Component.literal("Save price record"), b -> recordQuote())
                .bounds(left + 16, top + sy(228), 132, Math.max(16, sy(20))).build());
        addField(6, "Search item history", 270, panelWidth - 36);
        if (!initialSearch.isBlank()) fields[6].setValue(initialSearch);
        addRenderableWidget(Button.builder(Component.literal("Compare shops"), b -> showComparison())
                .bounds(left + 16, top + sy(300), 120, Math.max(16, sy(20))).build());
        addRenderableWidget(Button.builder(Component.literal(fetchingMarket ? "Fetching..." : "Fetch Donut AH"),
                b -> fetchDonutMarket())
                .bounds(left + 144, top + sy(300), 132, Math.max(16, sy(20))).build());
    }

    private void recordQuote() {
        try {
            String id = value(0).toLowerCase(Locale.ROOT);
            String name = value(1);
            String shop = value(2);
            BigDecimal total = new BigDecimal(value(3));
            long quantity = Long.parseLong(value(4));
            String source = value(5).isBlank() ? "User-entered" : value(5);
            Set<String> previouslyTriggered = triggeredAlertIds();
            workspace.recordQuote(id, name, shop, total, quantity, source);
            announceNewPricePings(previouslyTriggered);
            notice = "Saved sourced quote: " + total.toPlainString() + " for " + quantity + " item(s).";
            init();
        } catch (RuntimeException ex) {
            notice = "Enter a valid item ID, name, source, non-negative price and positive quantity.";
        }
    }

    private void showComparison() {
        String item = value(0);
        if (item.isBlank()) {
            notice = "Enter an item ID or name before comparing shops.";
            return;
        }
        minecraft.setScreen(new EconomyScreen(this, "comparison", item));
    }

    private void initHistory() {
        addField(0, "Search item database and price history", 86, panelWidth - 36);
        if (!initialSearch.isBlank()) fields[0].setValue(initialSearch);
        fields[0].setResponder(value -> historyScroll = 0);
    }

    private void initProfitCalculator() {
        int half = Math.max(100, (panelWidth - 48) / 2);
        addField(0, "Buy unit price", 88, half);
        addField(1, "Sell unit price", 88, half);
        fields[1].setX(left + panelWidth / 2 + 2);
        addField(2, "Quantity", 118, half);
        addField(3, "Fee percent", 118, half);
        fields[3].setX(left + panelWidth / 2 + 2);
        addRenderableWidget(Button.builder(Component.literal("Calculate profit"), b -> calculateProfit())
                .bounds(left + 16, top + sy(148), 130, Math.max(16, sy(20))).build());
    }

    private void initBulkCalculator() {
        addField(0, "Price per item", 88, panelWidth - 36);
        addField(1, "Stacks + extra items (e.g. 2+5)", 118, panelWidth - 36);
        addRenderableWidget(Button.builder(Component.literal("Calculate bulk total"), b -> calculateBulk())
                .bounds(left + 16, top + sy(150), 150, Math.max(16, sy(20))).build());
        addRenderableWidget(Button.builder(Component.literal("Full stacks only"), b -> {
            try {
                long stacks = Long.parseLong(value(1));
                notice = "Total for " + stacks + " stack(s): "
                        + EconomyWorkspace.stackTotal(new BigDecimal(value(0)), stacks, 0).toPlainString();
            } catch (RuntimeException ex) {
                notice = "Enter a non-negative price and whole number of stacks.";
            }
        }).bounds(left + 174, top + sy(150), 138, Math.max(16, sy(20))).build());
    }

    private void initQuickCalculator() {
        int half = Math.max(100, (panelWidth - 48) / 2);
        addField(0, "Number A", 88, half);
        addField(1, "Number B", 88, half);
        fields[1].setX(left + panelWidth / 2 + 2);
        int gap = 4;
        int buttonWidth = Math.max(50, (panelWidth - 48 - gap * 3) / 4);
        String[] labels = {"Add", "Subtract", "Multiply", "Divide"};
        String[] operations = {"add", "subtract", "multiply", "divide"};
        for (int i = 0; i < labels.length; i++) {
            final String operation = operations[i];
            addRenderableWidget(Button.builder(Component.literal(labels[i]),
                    b -> calculateQuick(operation))
                    .bounds(left + 18 + i * (buttonWidth + gap), top + sy(128),
                            buttonWidth, Math.max(16, sy(22))).build());
        }
    }

    private void calculateProfit() {
        try {
            var result = EconomyWorkspace.calculateProfit(new BigDecimal(value(0)),
                    new BigDecimal(value(1)), Long.parseLong(value(2)), new BigDecimal(value(3)));
            notice = "Profit " + result.profit().toPlainString() + " | fees "
                    + result.fee().toPlainString() + " | margin " + result.marginPercent().toPlainString() + "%";
        } catch (RuntimeException ex) {
            notice = "Enter valid prices, quantity and a fee percentage from 0 to 100.";
        }
    }

    private void calculateBulk() {
        try {
            String[] counts = value(1).replace(" ", "").split("\\+", -1);
            if (counts.length != 2) throw new IllegalArgumentException();
            BigDecimal total = EconomyWorkspace.stackTotal(new BigDecimal(value(0)),
                    Long.parseLong(counts[0]), Long.parseLong(counts[1]));
            notice = "Bulk total: " + total.toPlainString();
        } catch (RuntimeException ex) {
            notice = "Enter stack counts as stacks+extra items, for example 2+5.";
        }
    }

    private void calculateQuick(String operation) {
        try {
            BigDecimal a = new BigDecimal(value(0));
            BigDecimal b = new BigDecimal(value(1));
            BigDecimal result = switch (operation) {
                case "add" -> dev.ecoplus.extras.CalculatorEngine.add(a, b);
                case "subtract" -> dev.ecoplus.extras.CalculatorEngine.subtract(a, b);
                case "multiply" -> dev.ecoplus.extras.CalculatorEngine.multiply(a, b);
                case "divide" -> dev.ecoplus.extras.CalculatorEngine.divide(a, b, 8);
                default -> throw new IllegalArgumentException("Unknown operation.");
            };
            notice = "Result: " + result.stripTrailingZeros().toPlainString();
        } catch (ArithmeticException ex) {
            notice = "Division by zero is not allowed.";
        } catch (RuntimeException ex) {
            notice = "Enter two valid decimal numbers.";
        }
    }

    private void initAlerts() {
        addField(0, "Item ID (e.g. minecraft:diamond)", 88, panelWidth - 36);
        addField(1, "Alert when unit price is at or below", 118, panelWidth - 36);
        int gap = 4;
        int buttonWidth = (panelWidth - 32 - gap * 2) / 3;
        addRenderableWidget(Button.builder(Component.literal("Add ping"), b -> addPricePing())
                .bounds(left + 16, top + sy(150), buttonWidth, Math.max(16, sy(20))).build());
        addRenderableWidget(Button.builder(Component.literal("Clear hit"), b -> {
            workspace.clearTriggeredAlerts();
            notice = "Triggered price pings cleared.";
        }).bounds(left + 16 + buttonWidth + gap, top + sy(150),
                buttonWidth, Math.max(16, sy(20))).build());
        addRenderableWidget(Button.builder(Component.literal("Clear all"), b -> {
            workspace.clearAllPriceAlerts();
            notice = "All price pings removed.";
            init();
        }).bounds(left + 16 + (buttonWidth + gap) * 2, top + sy(150),
                buttonWidth, Math.max(16, sy(20))).build());

        List<EconomyWorkspace.PriceAlert> alerts = workspace.priceAlerts();
        int visible = Math.max(0, Math.min(12, (panelHeight - sy(260)) / Math.max(12, sy(16))));
        for (int i = 0; i < Math.min(visible, alerts.size()); i++) {
            String itemId = alerts.get(i).itemId();
            addRenderableWidget(Button.builder(Component.literal("Remove"), b -> {
                workspace.removePriceAlert(itemId);
                notice = "Removed price ping for " + itemId + ".";
                init();
            }).bounds(left + panelWidth - 82, top + sy(212 + i * 16),
                    64, Math.max(14, sy(14))).build());
        }
    }

    private static String canonicalMarketItemId(String rawItemId) {
        if (rawItemId == null || rawItemId.isBlank()) {
            throw new IllegalArgumentException("The market listing has no item ID.");
        }
        String value = rawItemId.trim().toLowerCase(Locale.ROOT);
        if (value.contains(":")) return value;

        String safePath = value.replaceAll("[^a-z0-9_./-]+", "_")
                .replaceAll("^_+|_+$", "");
        if (safePath.isBlank()) throw new IllegalArgumentException("Invalid market item ID.");
        var vanillaId = net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", safePath);
        return BuiltInRegistries.ITEM.containsKey(vanillaId)
                ? vanillaId.toString()
                : "server:" + safePath;
    }

    private Set<String> triggeredAlertIds() {
        Set<String> ids = new HashSet<>();
        for (EconomyWorkspace.PriceAlert alert : workspace.priceAlerts()) {
            if (alert.triggered()) ids.add(alert.itemId());
        }
        return ids;
    }

    private void announceNewPricePings(Set<String> previouslyTriggered) {
        if (minecraft == null || minecraft.player == null
                || !dev.ecoplus.features.FeatureDataStore.get().isFeatureEnabled("price-pings")) return;
        for (EconomyWorkspace.PriceAlert alert : workspace.priceAlerts()) {
            if (alert.triggered() && !previouslyTriggered.contains(alert.itemId())) {
                minecraft.player.displayClientMessage(Component.literal(
                        "ECO+ price ping: " + alert.itemId() + " reached "
                                + alert.triggeredUnitPrice().toPlainString()), false);
            }
        }
    }

    private void addPricePing() {
        try {
            Set<String> previouslyTriggered = triggeredAlertIds();
            workspace.addPriceAlert(value(0), new BigDecimal(value(1)));
            announceNewPricePings(previouslyTriggered);
            notice = "Price ping saved. It triggers when a new quote is at or below your ceiling.";
        } catch (RuntimeException ex) {
            notice = "Enter a valid item ID and non-negative price ceiling.";
        }
    }

    private void fetchDonutMarket() {
        if (fetchingMarket) return;
        var featureData = dev.ecoplus.features.FeatureDataStore.get();
        boolean spawnerShortcut = initialSearch.equalsIgnoreCase("spawner")
                && featureData.isFeatureEnabled("spawner-prices");
        if (!featureData.isFeatureEnabled("market-prices") && !spawnerShortcut) {
            notice = "Market price fetching is disabled in the feature directory.";
            return;
        }
        DonutSmpApiClient api = new DonutSmpApiClient(AssistantConfig.load());
        if (!api.hasApiKey()) {
            notice = "Set DONUTSMP_API_KEY in your environment to fetch live DonutSMP listings.";
            return;
        }
        String search = value(6);
        Set<String> previouslyTriggered = triggeredAlertIds();
        fetchingMarket = true;
        notice = "Fetching read-only DonutSMP Auction House listings...";
        api.fetchMarketListings(new DonutMarketQuery(search, "lowest_price"))
                .whenComplete((listings, error) -> minecraft.execute(() -> {
                    fetchingMarket = false;
                    if (error != null) {
                        Throwable cause = error;
                        while (cause.getCause() != null) cause = cause.getCause();
                        notice = "Market fetch failed: " + (cause.getMessage() == null
                                ? "unknown API error" : cause.getMessage());
                        return;
                    }
                    List<EconomyWorkspace.Quote> quotes = new ArrayList<>();
                    for (var listing : listings) {
                        try {
                            String marketItemId = canonicalMarketItemId(listing.itemId());
                            String variant = listing.variantData() + "|"
                                    + String.join("|", listing.lore());
                            if (!variant.equals("|")) {
                                String variantHash = Integer.toHexString(variant.hashCode());
                                if (marketItemId.length() > 86) marketItemId = marketItemId.substring(0, 86);
                                marketItemId = marketItemId + "#v" + variantHash;
                            }
                            quotes.add(new EconomyWorkspace.Quote(
                                    marketItemId,
                                    listing.displayName(),
                                    "DonutSMP AH · " + listing.seller(),
                                    listing.totalPrice(),
                                    listing.count(),
                                    "DonutSMP official API",
                                    Instant.now().toString()
                            ));
                        } catch (RuntimeException ignored) {
                            // Skip malformed rows without discarding valid rows in the response.
                        }
                    }
                    workspace.recordQuotes(quotes);
                    announceNewPricePings(previouslyTriggered);
                    notice = quotes.size() + " live listing quote(s) saved with source and timestamp.";
                }));
    }

    private void initInventory() {
        addRenderableWidget(Button.builder(Component.literal("Value current inventory"), b -> valueInventory())
                .bounds(left + 16, top + sy(86), 190, Math.max(16, sy(22))).build());
    }

    private void initComparison() {
        addField(0, "Item ID or name (e.g. minecraft:diamond)", 86, panelWidth - 36);
        if (!initialSearch.isBlank()) fields[0].setValue(initialSearch);
        int buttonGap = 4;
        int buttonWidth = (panelWidth - 36 - buttonGap) / 2;
        addRenderableWidget(Button.builder(Component.literal("Compare shops"), b -> loadComparison())
                .bounds(left + 16, top + sy(116), buttonWidth, Math.max(16, sy(22))).build());
        addRenderableWidget(Button.builder(Component.literal("Clear results"), b -> {
            comparisonQuotes = List.of();
            comparisonSearch = "";
            notice = "Comparison results cleared.";
        }).bounds(left + 16 + buttonWidth + buttonGap, top + sy(116),
                buttonWidth, Math.max(16, sy(22))).build());
    }

    private void loadComparison() {
        comparisonSearch = value(0);
        if (comparisonSearch.isBlank()) {
            notice = "Enter an item ID or name to compare recorded shop prices.";
            comparisonQuotes = List.of();
            return;
        }
        comparisonQuotes = workspace.compareShops(comparisonSearch);
        notice = comparisonQuotes.isEmpty()
                ? "No saved shop quotes found for " + comparisonSearch + "."
                : "Compared " + comparisonQuotes.size() + " sources using each source's latest quote.";
    }

    private void valueInventory() {
        if (minecraft == null || minecraft.player == null) {
            notice = "Join a world before valuing your inventory.";
            return;
        }
        Map<String, Long> quantities = new LinkedHashMap<>();
        var inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            quantities.merge(id, (long) stack.getCount(), Math::addExact);
        }
        try {
            inventoryResult = workspace.valueInventory(quantities);
            notice = "Known value: " + inventoryResult.knownValue().toPlainString()
                    + " across " + inventoryResult.knownItems() + " priced items. Unpriced item types: "
                    + inventoryResult.unpricedItems().size() + ".";
        } catch (RuntimeException ex) {
            notice = "Inventory valuation failed: " + ex.getMessage();
        }
    }

    private void addField(int index, String hint, int y, int fieldWidth) {
        EditBox box = addRenderableWidget(new EditBox(font, left + 18, top + sy(y),
                Math.max(100, Math.min(fieldWidth, panelWidth - 36)),
                Math.max(16, sy(20)), Component.literal(hint)));
        box.setMaxLength(120);
        box.setHint(Component.literal(hint));
        fields[index] = box;
    }

    private String fitText(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String shortened = value;
        while (shortened.length() > 3 && font.width(shortened + "...") > maxWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened + "...";
    }

    private String value(int index) {
        return fields[index] == null ? "" : fields[index].getValue().trim();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.fill(left + 16, top + 42, left + panelWidth - 16, top + 43, BORDER);
        graphics.drawString(font, "ECO+  /  ECONOMY WORKSPACE", left + 16, top + 16, TEXT);
        graphics.drawString(font, switch (page) {
            case MARKET -> "Price tracker · save quotes or fetch read-only DonutSMP listings";
            case DATABASE -> "Search saved items and the latest quote for each item";
            case HISTORY -> "Recorded price history and measured market movement";
            case PROFIT -> "Profit, fees and margin using exact decimal arithmetic";
            case BULK -> "Calculate 64-item stacks and extra item quantities";
            case QUICK -> "Exact decimal arithmetic with addition, subtraction, multiply and divide";
            case INVENTORY -> "Inventory value uses recorded prices only";
            case ALERTS -> "Price pings · set a maximum price per item";
            case COMPARISON -> "Compare the latest saved quote from each source";
        }, left + 16, top + 32, MUTED);
        if (page == Page.MARKET && panelHeight >= 480) {
            graphics.drawString(font, "LATEST ITEM DATABASE MATCHES", left + 16, top + 344, ACCENT);
            List<EconomyWorkspace.Quote> latestQuotes = workspace.latestQuotes(value(6), 6);
            List<EconomyWorkspace.Quote> history = workspace.history(value(6));
            for (int i = 0; i < latestQuotes.size(); i++) {
                var quote = latestQuotes.get(i);
                String historyLine = quote.displayName() + " · " + quote.unitPrice().toPlainString()
                        + "/item · " + quote.shop();
                graphics.drawString(font, fitText(historyLine, panelWidth - 244),
                        left + 16, top + 362 + i * 13, MUTED);
            }
            if (latestQuotes.isEmpty()) graphics.drawString(font, "No saved price records yet.",
                    left + 16, top + 362, MUTED);

            graphics.drawString(font, "Database items: "
                    + workspace.searchItems(value(6)).size(), left + 16, top + 443, MUTED);

            if (panelWidth >= 560 && !history.isEmpty()) {
                String chartItem = history.get(0).itemId();
                List<EconomyWorkspace.Quote> series = workspace.history(chartItem).stream()
                        .sorted(Comparator.comparing(q -> {
                            try { return Instant.parse(q.observedAt()); }
                            catch (RuntimeException ex) { return Instant.EPOCH; }
                        })).toList();
                if (series.size() >= 2) {
                    int chartX = left + panelWidth - 206;
                    int chartY = top + 348;
                    int chartWidth = 184;
                    int chartHeight = 64;
                    BigDecimal min = series.stream().map(EconomyWorkspace.Quote::unitPrice)
                            .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    BigDecimal max = series.stream().map(EconomyWorkspace.Quote::unitPrice)
                            .max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
                    graphics.drawString(font, "RECORDED PRICE HISTORY", chartX, chartY - 16, ACCENT);
                    graphics.fill(chartX, chartY, chartX + chartWidth, chartY + chartHeight, SURFACE);
                    int previousX = -1;
                    int previousY = -1;
                    for (int i = 0; i < series.size(); i++) {
                        double range = max.subtract(min).doubleValue();
                        double ratio = range <= 0 ? 0.5
                                : (series.get(i).unitPrice().subtract(min).doubleValue() / range);
                        int pointX = chartX + 4 + (chartWidth - 8) * i / Math.max(1, series.size() - 1);
                        int pointY = chartY + chartHeight - 6 - (int) Math.round(ratio * (chartHeight - 12));
                        if (previousX >= 0) {
                            int steps = Math.max(Math.abs(pointX - previousX), Math.abs(pointY - previousY));
                            for (int step = 0; step <= steps; step++) {
                                int px = previousX + (pointX - previousX) * step / Math.max(1, steps);
                                int py = previousY + (pointY - previousY) * step / Math.max(1, steps);
                                graphics.fill(px, py, px + 2, py + 2, ACCENT);
                            }
                        }
                        previousX = pointX;
                        previousY = pointY;
                    }
                    workspace.changeOverSevenDays(chartItem).ifPresentOrElse(
                            change -> graphics.drawString(font, "7d change: "
                                    + (change.signum() > 0 ? "+" : "")
                                    + change.toPlainString() + "%", chartX, chartY + chartHeight + 8, MUTED),
                            () -> graphics.drawString(font, "7d change: not enough history",
                                    chartX, chartY + chartHeight + 8, MUTED)
                    );
                }
            }

            if (showComparison) {
                List<EconomyWorkspace.Quote> shops = workspace.compareShops(comparisonItem);
                String comparison = shops.isEmpty() ? "No recorded quotes for " + comparisonItem
                        : "Best recorded: " + shops.get(0).shop() + " · "
                                + shops.get(0).unitPrice().toPlainString() + " per item";
                graphics.drawString(font, fitText(comparison, panelWidth - 36),
                        left + 16, top + 444, ACCENT);
            }
        } else if (page == Page.MARKET) {
            graphics.drawString(font, "Saved records: " + workspace.quoteCount()
                    + " · Increase window height to view history and comparison charts.",
                    left + 16, top + sy(184), MUTED);
        } else if (page == Page.DATABASE || page == Page.HISTORY) {
            List<EconomyWorkspace.Quote> items = workspace.latestQuotes(value(0), 100);
            List<EconomyWorkspace.Quote> matchingHistory = workspace.history(value(0));
            graphics.drawString(font, (page == Page.DATABASE ? "ITEM DATABASE" : "MARKET HISTORY")
                    + " · " + workspace.searchItems(value(0)).size() + " MATCHING ITEM(S)",
                    left + 16, top + sy(126), ACCENT);
            int visible = Math.max(1, Math.min(14, (panelHeight - sy(166)) / Math.max(12, sy(16))));
            int maxScroll = Math.max(0, items.size() - visible);
            historyScroll = Math.max(0, Math.min(historyScroll, maxScroll));
            if (items.isEmpty()) {
                graphics.drawString(font, "No saved prices match this search. Add a quote in Market first.",
                        left + 16, top + sy(150), MUTED);
            }
            for (int i = 0; i < Math.min(visible, items.size() - historyScroll); i++) {
                var quote = items.get(i + historyScroll);
                String line = quote.displayName() + " · " + quote.unitPrice().toPlainString()
                        + "/item · " + quote.shop() + " · " + quote.source();
                int maxWidth = panelWidth >= 560 ? panelWidth - 244 : panelWidth - 36;
                graphics.drawString(font, fitText(line, maxWidth),
                        left + 16, top + sy(150 + i * 16), i == 0 ? ACCENT : MUTED);
            }
            if (maxScroll > 0) {
                graphics.drawString(font, "Scroll for more · " + (historyScroll + 1) + "–"
                        + Math.min(items.size(), historyScroll + visible) + " of " + items.size(),
                        left + 16, top + panelHeight - sy(64), MUTED);
            }
            if (page == Page.HISTORY && panelWidth >= 560 && !matchingHistory.isEmpty()) {
                String selectedItem = matchingHistory.get(0).itemId();
                List<EconomyWorkspace.Quote> series = workspace.history(selectedItem).stream()
                        .sorted(Comparator.comparing(q -> {
                            try { return Instant.parse(q.observedAt()); }
                            catch (RuntimeException ex) { return Instant.EPOCH; }
                        })).limit(80).toList();
                if (series.size() >= 2) {
                    int chartX = left + panelWidth - 206;
                    int chartY = top + sy(150);
                    int chartWidth = 184;
                    int chartHeight = Math.max(56, sy(90));
                    BigDecimal min = series.stream().map(EconomyWorkspace.Quote::unitPrice)
                            .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    BigDecimal max = series.stream().map(EconomyWorkspace.Quote::unitPrice)
                            .max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
                    graphics.drawString(font, fitText("PRICE HISTORY · " + series.get(0).displayName(), 184),
                            chartX, chartY - 16, ACCENT);
                    graphics.fill(chartX, chartY, chartX + chartWidth, chartY + chartHeight, SURFACE);
                    int previousX = -1;
                    int previousY = -1;
                    for (int i = 0; i < series.size(); i++) {
                        double range = max.subtract(min).doubleValue();
                        double ratio = range <= 0 ? 0.5
                                : (series.get(i).unitPrice().subtract(min).doubleValue() / range);
                        int pointX = chartX + 4 + (chartWidth - 8) * i / Math.max(1, series.size() - 1);
                        int pointY = chartY + chartHeight - 6 - (int) Math.round(ratio * (chartHeight - 12));
                        if (previousX >= 0) {
                            int steps = Math.max(Math.abs(pointX - previousX), Math.abs(pointY - previousY));
                            for (int step = 0; step <= steps; step++) {
                                int px = previousX + (pointX - previousX) * step / Math.max(1, steps);
                                int py = previousY + (pointY - previousY) * step / Math.max(1, steps);
                                graphics.fill(px, py, px + 2, py + 2, ACCENT);
                            }
                        }
                        previousX = pointX;
                        previousY = pointY;
                    }
                    workspace.changeOverSevenDays(selectedItem).ifPresentOrElse(
                            change -> graphics.drawString(font, "7d change: "
                                    + (change.signum() > 0 ? "+" : "")
                                    + change.toPlainString() + "%", chartX, chartY + chartHeight + 8, MUTED),
                            () -> graphics.drawString(font, "7d change: not enough history",
                                    chartX, chartY + chartHeight + 8, MUTED)
                    );
                }
            }
        } else if (page == Page.ALERTS) {
            List<EconomyWorkspace.PriceAlert> alerts = workspace.priceAlerts();
            graphics.drawString(font, "SAVED PRICE PINGS (" + alerts.size() + ")", left + 16, top + sy(192), ACCENT);
            if (alerts.isEmpty()) {
                graphics.drawString(font, "No price pings configured.", left + 16, top + sy(214), MUTED);
            }
            int visibleAlerts = Math.max(0, Math.min(12, (panelHeight - sy(260)) / Math.max(12, sy(16))));
            for (int i = 0; i < Math.min(visibleAlerts, alerts.size()); i++) {
                var alert = alerts.get(i);
                String line = alert.itemId() + " ≤ " + alert.ceilingUnitPrice().toPlainString()
                        + (alert.triggered() ? " · HIT at " + alert.triggeredUnitPrice().toPlainString() : " · WAITING");
                graphics.drawString(font, fitText(line, panelWidth - 120),
                        left + 16, top + sy(214 + i * 16),
                        alert.triggered() ? ACCENT : MUTED);
            }
        } else if (page == Page.COMPARISON) {
            graphics.drawString(font, "LATEST PRICE PER SOURCE · LOWEST UNIT PRICE FIRST",
                    left + 16, top + sy(158), ACCENT);
            if (comparisonQuotes.isEmpty()) {
                graphics.drawString(font, "No comparison loaded. Enter an item and select Compare saved shops.",
                        left + 16, top + sy(182), MUTED);
            } else {
                graphics.drawString(font, comparisonQuotes.size() + " source(s) matched for " + comparisonSearch,
                        left + 16, top + sy(180), MUTED);
                int visible = Math.max(0, Math.min(14, (panelHeight - sy(230)) / Math.max(12, sy(18))));
                for (int i = 0; i < Math.min(visible, comparisonQuotes.size()); i++) {
                    var quote = comparisonQuotes.get(i);
                    String line = (i + 1) + ". " + quote.shop() + "  ·  "
                            + quote.unitPrice().toPlainString() + " / item  ·  "
                            + quote.totalPrice().toPlainString() + " for " + quote.quantity();
                    graphics.drawString(font, fitText(line, panelWidth - 36),
                            left + 16, top + sy(202 + i * 18), i == 0 ? ACCENT : MUTED);
                }
                if (comparisonQuotes.size() > visible && visible > 0) {
                    graphics.drawString(font, (comparisonQuotes.size() - visible)
                            + " more source(s) not shown.", left + 16,
                            top + sy(202 + visible * 18), MUTED);
                }
            }
        } else if (page == Page.INVENTORY) {
            graphics.drawString(font, "Unpriced items are excluded, not counted as zero.",
                    left + 16, top + 126, WARN);
            graphics.drawString(font, "Record verified prices in Market to improve coverage.",
                    left + 16, top + 144, MUTED);
            if (inventoryResult != null) {
                graphics.drawString(font, "KNOWN INVENTORY VALUE: "
                        + inventoryResult.knownValue().toPlainString(), left + 16, top + 174, ACCENT);
                graphics.drawString(font, "Priced item quantity: " + inventoryResult.knownItems()
                        + " · Unpriced item types: " + inventoryResult.unpricedItems().size(),
                        left + 16, top + 192, MUTED);
                int visible = Math.max(0, Math.min(8, (panelHeight - 250) / 14));
                for (int i = 0; i < Math.min(visible, inventoryResult.unpricedItems().size()); i++) {
                    String line = inventoryResult.unpricedItems().get(i);
                    graphics.drawString(font, fitText("Unpriced: " + line, panelWidth - 36),
                            left + 16, top + 216 + i * 14, WARN);
                }
                if (inventoryResult.unpricedItems().size() > visible && visible > 0) {
                    graphics.drawString(font, (inventoryResult.unpricedItems().size() - visible)
                            + " more unpriced item types not shown.", left + 16,
                            top + 216 + visible * 14, MUTED);
                }
            } else {
                graphics.drawString(font, "Press Value current inventory to calculate.", left + 16, top + 174, MUTED);
            }
        }
        graphics.drawString(font, notice, left + 16, top + panelHeight - 42,
                notice.startsWith("Enter") || notice.startsWith("Inventory valuation failed") ? WARN : MUTED);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (page == Page.HISTORY && mouseX >= left && mouseX <= left + panelWidth
                && mouseY >= top + sy(120) && mouseY <= top + panelHeight - sy(48)) {
            List<EconomyWorkspace.Quote> items = workspace.latestQuotes(value(0), 100);
            int visible = Math.max(1, Math.min(14, (panelHeight - sy(166)) / Math.max(12, sy(16))));
            int maxScroll = Math.max(0, items.size() - visible);
            historyScroll = Math.max(0, Math.min(maxScroll,
                    historyScroll - (int) Math.signum(verticalAmount) * 3));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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
