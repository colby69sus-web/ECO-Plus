package dev.ecoplus.screens;

import dev.ecoplus.features.FeatureDataStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Search-first feature launcher inspired by modern modular client menus.
 * Cards route only to features that have a usable screen today; unavailable
 * integrations are visible but never pretend to work.
 */
public final class FeatureDirectoryScreen extends Screen {
    private static final int PANEL = 0xE90A1119;
    private static final int TILE = 0xE91B2936;
    private static final int TILE_HOVER = 0xF0263B4B;
    private static final int BORDER = 0xFF334959;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF68D9BE;
    private static final int READY = 0xFF80D8A0;
    private static final int LIMITED = 0xFFFFC779;

    private record Tile(String category, String title, String description,
                        String status, String destination) { }
    private record HitBox(int x, int y, int width, int height, Tile tile) { }

    private static final List<Tile> TILES = List.of(
            new Tile("TRADING & ECONOMY", "Market prices", "Save quotes or fetch read-only DonutSMP listings", "LIMITED", "economy"),
            new Tile("TRADING & ECONOMY", "Profit calculator", "Buy, sell, quantity, fees and margin", "READY", "profit"),
            new Tile("TRADING & ECONOMY", "Shop comparison", "Compare latest saved quote per shop", "READY", "comparison"),
            new Tile("TRADING & ECONOMY", "Item database", "Search saved items and latest recorded prices", "READY", "database"),
            new Tile("TRADING & ECONOMY", "Market history", "Browse quotes and measured price movement", "READY", "history"),
            new Tile("TRADING & ECONOMY", "Inventory value", "Value inventory from recorded prices only", "READY", "inventory"),
            new Tile("TRADING & ECONOMY", "Stack & bulk calculator", "64-item stacks and extra item quantities", "READY", "bulk"),
            new Tile("TRADING & ECONOMY", "Price pings", "Alert when a new saved quote reaches your limit", "LIMITED", "alerts"),
            new Tile("TRADING & ECONOMY", "Worth import", "Review parsed server output before saving prices", "LIMITED", "worth"),
            new Tile("TRADING & ECONOMY", "Custom economy HUD", "Set position for saved-price and farming overlay", "READY", "hud"),
            new Tile("TRADING & ECONOMY", "Spawner prices", "Search saved quotes and DonutSMP AH listings", "LIMITED", "spawners"),
            new Tile("STREAMER", "Auction tracker", "Record verified bids and follow the current lead", "LIMITED", "streamer-auction"),
            new Tile("STREAMER", "Giveaway roster", "Free-entry participant list and local draw", "READY", "streamer-giveaway"),
            new Tile("STREAMER", "Stream alerts", "Compose and keep local alert messages", "LIMITED", "streamer-alerts"),
            new Tile("STREAMER", "Donations ledger", "Track manually verified incoming payments", "READY", "donations"),
            new Tile("FARMING", "Session statistics", "Verified payouts, items and revenue per hour", "LIMITED", "farming"),
            new Tile("FARMING", "Minute test", "Save a 60-second verified payout sample", "READY", "farming-minute"),
            new Tile("FARMING", "Sell macro", "Not included: automated inventory selling", "NOT INCLUDED", ""),
            new Tile("CHAT & SAFETY", "Phrase alerts", "Highlight words and phrases in visible chat", "READY", "chat-rules"),
            new Tile("CHAT & SAFETY", "TPA & payment warnings", "Warn about outgoing sensitive commands", "LIMITED", "chat-warnings"),
            new Tile("CHAT & SAFETY", "Second chat panel", "Local filtered message history", "LIMITED", "chat-second"),
            new Tile("CHAT & SAFETY", "Ad phrase filter", "Hide custom phrases from your local chat view", "LIMITED", "chat-rules"),
            new Tile("CHAT & SAFETY", "Colour-code editor", "Preview and copy formatted text", "READY", "colour"),
            new Tile("EXTRAS", "To-do list", "Local tasks and progress", "READY", "extras"),
            new Tile("EXTRAS", "Reminders", "One-time and daily local notifications", "READY", "reminders"),
            new Tile("EXTRAS", "Quick calculator", "Exact decimal arithmetic with four operations", "READY", "quick"),
            new Tile("EXTRAS", "Command hotkeys", "Not enabled: no automatic command execution", "NOT INCLUDED", ""),
            new Tile("CLIENT QUALITY OF LIFE", "Sound controls", "Adjust Minecraft sound categories separately", "READY", "sound"),
            new Tile("CLIENT QUALITY OF LIFE", "Display layout", "HUD position preferences", "LIMITED", "hud"),
            new Tile("CLIENT QUALITY OF LIFE", "Durability warnings", "Low-wear reminders for inventory items", "READY", "durability"),
            new Tile("STUDIOS & COSMETICS", "Texture mixer", "Preview non-combat resource-pack categories", "IN DEVELOPMENT", ""),
            new Tile("STUDIOS & COSMETICS", "Totem studio", "Custom cosmetic preview", "IN DEVELOPMENT", ""),
            new Tile("STUDIOS & COSMETICS", "Armour trim planner", "Plan defensive armour trim combinations", "IN DEVELOPMENT", ""),
            new Tile("WORLD & WAYPOINTS", "Local waypoints", "Private coordinate bookmarks on this device", "READY", "waypoints"),
            new Tile("WORLD & WAYPOINTS", "RTP map", "Needs a trusted, server-specific landing-point source", "SOURCE NEEDED", "")
    );

    private final Screen parent;
    private final List<HitBox> hitBoxes = new ArrayList<>();
    private EditBox searchBox;
    private String query = "";
    private int left, top, panelWidth, panelHeight;
    private int viewportTop, viewportBottom, contentHeight, scrollOffset;
    private int columns, tileWidth;
    private String notice = "Left-click to open · Right-click a tile to enable or disable it.";

    public FeatureDirectoryScreen(Screen parent) {
        super(Component.literal("ECO+"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(160, Math.min(1120, width - 16));
        panelHeight = Math.max(160, Math.min(720, height - 16));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        columns = panelWidth >= 980 ? 4 : panelWidth >= 690 ? 3 : panelWidth >= 480 ? 2 : 1;
        int gap = 8;
        tileWidth = Math.max(112, (panelWidth - 36 - gap * (columns - 1)) / columns);
        viewportTop = top + 98;
        viewportBottom = top + panelHeight - 44;

        searchBox = addRenderableWidget(new EditBox(font, left + 18, top + 58,
                Math.min(360, panelWidth - 36), 22, Component.literal("Search features...")));
        searchBox.setHint(Component.literal("Search features..."));
        searchBox.setMaxLength(64);
        searchBox.setValue(query);
        searchBox.setResponder(value -> {
            query = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
            scrollOffset = 0;
        });
    }

    private List<Tile> visibleTiles() {
        if (query.isBlank()) return TILES;
        return TILES.stream().filter(tile -> (tile.category() + " " + tile.title() + " "
                + tile.description() + " " + tile.status()).toLowerCase(Locale.ROOT).contains(query)).toList();
    }

    private int calculateContentHeight(List<Tile> tiles) {
        int y = 0;
        String previous = "";
        int indexInGroup = 0;
        for (Tile tile : tiles) {
            if (!tile.category().equals(previous)) {
                if (!previous.isEmpty() && indexInGroup % columns != 0) y += 62;
                y += 24;
                previous = tile.category();
                indexInGroup = 0;
            }
            indexInGroup++;
            if (indexInGroup % columns == 0) y += 62;
        }
        if (indexInGroup % columns != 0) y += 62;
        return y + 8;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.drawString(font, "ECO+  /  MODULE DIRECTORY", left + 18, top + 16, TEXT);
        graphics.drawString(font, "Economy intelligence and client-side tools", left + 18, top + 33, MUTED);
        graphics.drawString(font, "J  AI", left + panelWidth - 52, top + 16, ACCENT);
        graphics.drawString(font, "Right-click a tile to toggle it", left + 18, top + 82, MUTED);
        graphics.fill(left + 18, top + 88, left + panelWidth - 18, top + 89, BORDER);

        List<Tile> tiles = visibleTiles();
        contentHeight = calculateContentHeight(tiles);
        int maxScroll = Math.max(0, contentHeight - (viewportBottom - viewportTop));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        hitBoxes.clear();

        graphics.enableScissor(left + 10, viewportTop, left + panelWidth - 10, viewportBottom);
        int y = viewportTop - scrollOffset;
        String previous = "";
        int indexInGroup = 0;
        int column = 0;
        for (Tile tile : tiles) {
            if (!tile.category().equals(previous)) {
                if (!previous.isEmpty() && column != 0) y += 62;
                y += 3;
                graphics.drawString(font, tile.category(), left + 18, y + 3, ACCENT);
                y += 20;
                previous = tile.category();
                column = 0;
                indexInGroup = 0;
            }

            int x = left + 18 + column * (tileWidth + 8);
            int cardY = y;
            boolean hovered = mouseX >= x && mouseX < x + tileWidth
                    && mouseY >= cardY && mouseY < cardY + 52
                    && mouseY >= viewportTop && mouseY < viewportBottom;
            graphics.fill(x, cardY, x + tileWidth, cardY + 52, hovered ? TILE_HOVER : TILE);
            graphics.fill(x, cardY, x + 2, cardY + 52,
                    tile.status().equals("READY") ? READY
                            : tile.status().equals("LIMITED") ? LIMITED : BORDER);
            graphics.drawString(font, fit(tile.title(), tileWidth - 20), x + 10, cardY + 8, TEXT);
            graphics.drawString(font, fit(tile.description(), tileWidth - 20), x + 10, cardY + 23, MUTED);
            int statusColor = tile.status().equals("READY") ? READY
                    : tile.status().equals("LIMITED") ? LIMITED : MUTED;
            graphics.drawString(font, tile.status(), x + 10, cardY + 39, statusColor);
            if (tile.destination() != null && !tile.destination().isEmpty()) {
                boolean enabled = isEnabled(tile);
                String toggleText = enabled ? "ON" : "OFF";
                int toggleColor = enabled ? READY : MUTED;
                graphics.drawString(font, toggleText, x + tileWidth - 10 - font.width(toggleText),
                        cardY + 39, toggleColor);
                hitBoxes.add(new HitBox(x, cardY, tileWidth, 52, tile));
            }
            column++;
            indexInGroup++;
            if (column >= columns) {
                column = 0;
                y += 62;
            }
        }
        if (column != 0) y += 62;
        graphics.disableScissor();

        graphics.drawString(font, fit(notice, panelWidth - 36),
                left + 18, top + panelHeight - 42, MUTED);
        graphics.drawString(font, tiles.size() + " modules · " + TILES.size() + " listed",
                left + 18, top + panelHeight - 26, MUTED);
        if (maxScroll > 0) {
            int trackHeight = viewportBottom - viewportTop;
            int thumbHeight = Math.max(24, trackHeight * trackHeight / contentHeight);
            int thumbY = viewportTop + (trackHeight - thumbHeight) * scrollOffset / maxScroll;
            graphics.fill(left + panelWidth - 7, viewportTop, left + panelWidth - 4, viewportBottom, BORDER);
            graphics.fill(left + panelWidth - 7, thumbY, left + panelWidth - 4, thumbY + thumbHeight, ACCENT);
        }
        if (tiles.isEmpty()) {
            graphics.drawCenteredString(font, "No features match that search.", width / 2,
                    viewportTop + 18, MUTED);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() == 0 || event.button() == 1) {
            for (HitBox box : hitBoxes) {
                if (mouseX >= box.x() && mouseX < box.x() + box.width()
                        && mouseY >= box.y() && mouseY < box.y() + box.height()
                        && mouseY >= viewportTop && mouseY < viewportBottom) {
                    if (event.button() == 1) {
                        boolean next = !isEnabled(box.tile());
                        try {
                            FeatureDataStore.get().setFeatureEnabled(featureKey(box.tile()), next);
                            notice = box.tile().title() + (next ? " enabled." : " disabled.");
                        } catch (RuntimeException error) {
                            notice = "Could not save that feature setting.";
                        }
                        return true;
                    }
                    if (!isEnabled(box.tile())) {
                        notice = box.tile().title() + " is disabled. Right-click its tile to enable it.";
                        return true;
                    }
                    open(box.tile());
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= left && mouseX <= left + panelWidth
                && mouseY >= viewportTop && mouseY <= viewportBottom) {
            int maxScroll = Math.max(0, contentHeight - (viewportBottom - viewportTop));
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount) * 42));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private String fit(String value, int maximumWidth) {
        if (font.width(value) <= maximumWidth) return value;
        String shortened = value;
        while (shortened.length() > 3 && font.width(shortened + "...") > maximumWidth) {
            shortened = shortened.substring(0, shortened.length() - 1);
        }
        return shortened + "...";
    }

    private boolean isEnabled(Tile tile) {
        return FeatureDataStore.get().isFeatureEnabled(featureKey(tile));
    }

    private String featureKey(Tile tile) {
        return tile.title().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    private void open(Tile tile) {
        if (!isEnabled(tile)) {
            notice = tile.title() + " is disabled. Right-click its tile to enable it.";
            return;
        }
        Screen next = switch (tile.destination()) {
            case "economy" -> new EconomyScreen(this);
            case "comparison" -> new EconomyScreen(this, "comparison");
            case "database" -> new EconomyScreen(this, "database");
            case "history" -> new EconomyScreen(this, "history");
            case "spawners" -> new EconomyScreen(this, "market", "spawner");
            case "worth" -> new WorthImportScreen(this);
            case "sound" -> new SoundControlsScreen(this);
            case "durability" -> new DurabilitySettingsScreen(this);
            case "calculator" -> new EconomyScreen(this, "quick");
            case "profit" -> new EconomyScreen(this, "profit");
            case "bulk" -> new EconomyScreen(this, "bulk");
            case "quick" -> new EconomyScreen(this, "quick");
            case "inventory" -> new EconomyScreen(this, "inventory");
            case "alerts" -> new EconomyScreen(this, "alerts");
            case "donations" -> new DonationLedgerScreen(this);
            case "hud" -> new EconomyHudSettingsScreen(this);
            case "streamer", "streamer-auction" -> new FeatureHubScreen(this, "STREAMER", "auction");
            case "streamer-giveaway" -> new FeatureHubScreen(this, "STREAMER", "giveaway");
            case "streamer-alerts" -> new FeatureHubScreen(this, "STREAMER", "alerts");
            case "chat", "chat-rules" -> new FeatureHubScreen(this, "CHAT", "rules");
            case "chat-warnings" -> new FeatureHubScreen(this, "CHAT", "warnings");
            case "chat-second" -> new FeatureHubScreen(this, "CHAT", "second");
            case "colour" -> new ColorCodeScreen(this);
            case "reminders" -> new ReminderScreen(this);
            case "waypoints" -> new WaypointsScreen(this);
            case "extras" -> new FeatureHubScreen(this, "EXTRAS");
            case "farming" -> new FeatureHubScreen(this, "FARMING", "session");
            case "farming-minute" -> new FeatureHubScreen(this, "FARMING", "minute");
            default -> null;
        };
        if (next != null) minecraft.setScreen(next);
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
