package dev.ecoplus.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Local-first economy workspace shared by the price tracker, item database,
 * shop comparison, market history, inventory valuation and calculators.
 *
 * Every saved quote keeps its source and timestamp. Manually entered prices
 * are explicitly labelled as user supplied; they are never presented as live
 * server prices.
 */
public final class EconomyWorkspace {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_QUOTES = 5000;
    private static final int MAX_ITEM_NAME = 96;
    private static EconomyWorkspace current;

    private List<Quote> quotes = new ArrayList<>();
    private List<PriceAlert> priceAlerts = new ArrayList<>();

    public record Quote(
            String itemId,
            String displayName,
            String shop,
            BigDecimal totalPrice,
            long quantity,
            String source,
            String observedAt
    ) {
        public Quote {
            if (itemId == null || itemId.isBlank() || itemId.length() > MAX_ITEM_NAME)
                throw new IllegalArgumentException("A valid item ID is required.");
            if (displayName == null || displayName.isBlank() || displayName.length() > MAX_ITEM_NAME)
                throw new IllegalArgumentException("A valid item name is required.");
            if (shop == null || shop.isBlank() || shop.length() > MAX_ITEM_NAME)
                throw new IllegalArgumentException("A shop or source name is required.");
            if (totalPrice == null || totalPrice.signum() < 0 || quantity <= 0)
                throw new IllegalArgumentException("Price must be non-negative and quantity must be positive.");
            if (source == null || source.isBlank() || observedAt == null || observedAt.isBlank())
                throw new IllegalArgumentException("Quote source and timestamp are required.");
        }

        public BigDecimal unitPrice() {
            return totalPrice.divide(BigDecimal.valueOf(quantity), 8, RoundingMode.HALF_UP)
                    .stripTrailingZeros();
        }
    }

    public record PriceAlert(String itemId, BigDecimal ceilingUnitPrice,
                             String createdAt, String triggeredAt,
                             BigDecimal triggeredUnitPrice) {
        public boolean triggered() {
            return triggeredAt != null && !triggeredAt.isBlank();
        }
    }

    public record ProfitResult(BigDecimal revenue, BigDecimal cost, BigDecimal fee,
                               BigDecimal profit, BigDecimal marginPercent) { }

    public record InventoryResult(BigDecimal knownValue, long knownItems,
                                  List<String> unpricedItems) {
        public InventoryResult {
            unpricedItems = List.copyOf(unpricedItems);
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("ecoplus-economy.json");
    }

    public static synchronized EconomyWorkspace get() {
        if (current != null) return current;
        Path path = path();
        if (Files.exists(path)) {
            try {
                EconomyWorkspace loaded = GSON.fromJson(Files.readString(path), EconomyWorkspace.class);
                if (loaded != null) {
                    loaded.normalize();
                    current = loaded;
                    return current;
                }
            } catch (Exception ignored) {
                // Corrupt local data must not prevent Minecraft from launching.
            }
        }
        current = new EconomyWorkspace();
        return current;
    }

    public synchronized void recordQuote(String itemId, String displayName, String shop,
                                          BigDecimal totalPrice, long quantity, String source) {
        Quote quote = new Quote(canonicalItemId(itemId), displayName.trim(),
                shop.trim(), totalPrice, quantity, source.trim(), Instant.now().toString());
        recordQuotes(List.of(quote));
    }

    /** Adds a batch of sourced listings with one disk write instead of one write per row. */
    public synchronized void recordQuotes(List<Quote> incoming) {
        if (incoming == null || incoming.isEmpty()) return;
        for (Quote quote : incoming) {
            if (quote == null) continue;
            Quote canonical = canonicalItemId(quote.itemId()).equals(quote.itemId())
                    ? quote
                    : new Quote(canonicalItemId(quote.itemId()), quote.displayName(), quote.shop(),
                            quote.totalPrice(), quote.quantity(), quote.source(), quote.observedAt());
            quotes.add(0, canonical);
            triggerMatchingAlerts(canonical);
        }
        if (quotes.size() > MAX_QUOTES) quotes.subList(MAX_QUOTES, quotes.size()).clear();
        save();
    }

    public synchronized List<Quote> history(String itemQuery) {
        String query = normalizeQuery(itemQuery);
        if (query.isEmpty()) return List.copyOf(quotes);
        return quotes.stream()
                .filter(q -> q.itemId().contains(query)
                        || q.displayName().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    /** Searchable item database derived only from recorded, sourced quotes. */
    public synchronized List<String> searchItems(String query) {
        String normalized = normalizeQuery(query);
        Map<String, String> unique = new LinkedHashMap<>();
        for (Quote quote : quotes) {
            if (normalized.isEmpty()
                    || quote.itemId().contains(normalized)
                    || quote.displayName().toLowerCase(Locale.ROOT).contains(normalized)) {
                unique.putIfAbsent(quote.itemId(), quote.displayName() + " [" + quote.itemId() + "]");
            }
        }
        return List.copyOf(unique.values());
    }

    /** Latest saved quote per distinct item, sorted newest-first, with optional text filtering. */
    public synchronized List<Quote> latestQuotes(String itemQuery, int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException("Quote result limit must be between 1 and 100.");
        }
        String query = normalizeQuery(itemQuery);
        Map<String, Quote> latestByItem = new LinkedHashMap<>();
        for (Quote quote : quotes) {
            if (query.isBlank()
                    || quote.itemId().contains(query)
                    || quote.displayName().toLowerCase(Locale.ROOT).contains(query)) {
                latestByItem.putIfAbsent(canonicalItemId(quote.itemId()), quote);
                if (latestByItem.size() >= limit) break;
            }
        }
        return List.copyOf(latestByItem.values());
    }

    /** Latest observed unit price per item, never an assumed zero. */
    public synchronized Optional<Quote> latest(String itemId) {
        String id = canonicalItemId(itemId);
        return quotes.stream().filter(q -> canonicalItemId(q.itemId()).equals(id)).findFirst();
    }

    /** Compares shop quotes by unit price; the newest quote per shop is used. */
    public synchronized List<Quote> compareShops(String itemIdOrName) {
        return compareShops(quotes, itemIdOrName);
    }

    /** Pure comparison helper: latest quote per source, sorted by unit price. */
    public static List<Quote> compareShops(List<Quote> sourceQuotes, String itemIdOrName) {
        if (sourceQuotes == null) return List.of();
        String query = normalizeQuery(itemIdOrName);
        if (query.isBlank()) return List.of();
        String id = canonicalItemId(query);
        boolean exactIdExists = sourceQuotes.stream().filter(java.util.Objects::nonNull)
                .anyMatch(quote -> canonicalItemId(quote.itemId()).equals(id));
        boolean queryIsId = query.contains(":") || exactIdExists;
        Map<String, Quote> latestByShop = new LinkedHashMap<>();
        for (Quote quote : sourceQuotes) {
            if (quote == null) continue;
            boolean sameId = canonicalItemId(quote.itemId()).equals(id);
            boolean exactDisplayName = !queryIsId
                    && quote.displayName().equalsIgnoreCase(query)
                    && !quote.itemId().contains("#v");
            if (sameId || exactDisplayName) {
                latestByShop.putIfAbsent(quote.shop().toLowerCase(Locale.ROOT), quote);
            }
        }
        return latestByShop.values().stream()
                .sorted(Comparator.comparing(Quote::unitPrice))
                .toList();
    }

    public static ProfitResult calculateProfit(BigDecimal buyUnit, BigDecimal sellUnit,
                                               long quantity, BigDecimal feePercent) {
        if (buyUnit == null || sellUnit == null || feePercent == null
                || buyUnit.signum() < 0 || sellUnit.signum() < 0
                || feePercent.signum() < 0 || feePercent.compareTo(BigDecimal.valueOf(100)) > 0
                || quantity <= 0) {
            throw new IllegalArgumentException("Enter valid non-negative prices, a fee from 0–100%, and a positive quantity.");
        }
        BigDecimal cost = buyUnit.multiply(BigDecimal.valueOf(quantity));
        BigDecimal revenue = sellUnit.multiply(BigDecimal.valueOf(quantity));
        BigDecimal fee = revenue.multiply(feePercent).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP);
        BigDecimal profit = revenue.subtract(fee).subtract(cost);
        BigDecimal margin = revenue.signum() == 0 ? BigDecimal.ZERO
                : profit.multiply(BigDecimal.valueOf(100)).divide(revenue, 2, RoundingMode.HALF_UP);
        return new ProfitResult(revenue, cost, fee, profit, margin);
    }

    /** Minecraft stack and bulk calculator; a stack is exactly 64 items. */
    public static BigDecimal stackTotal(BigDecimal unitPrice, long stacks, long extraItems) {
        if (unitPrice == null || unitPrice.signum() < 0 || stacks < 0
                || extraItems < 0 || extraItems >= 64) {
            throw new IllegalArgumentException("Use a non-negative price and valid stack/item counts.");
        }
        long quantity = Math.addExact(Math.multiplyExact(stacks, 64L), extraItems);
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public synchronized InventoryResult valueInventory(Map<String, Long> quantities) {
        if (quantities == null) throw new IllegalArgumentException("Inventory is required.");
        BigDecimal total = BigDecimal.ZERO;
        long knownItems = 0;
        List<String> unknown = new ArrayList<>();
        for (Map.Entry<String, Long> entry : quantities.entrySet()) {
            String id = normalizeQuery(entry.getKey());
            Long count = entry.getValue();
            if (id.isEmpty() || count == null || count < 0)
                throw new IllegalArgumentException("Invalid inventory item or quantity.");
            if (count == 0) continue;
            Optional<Quote> price = latest(id);
            if (price.isEmpty()) {
                unknown.add(id + " x" + count);
                continue;
            }
            total = total.add(price.get().unitPrice().multiply(BigDecimal.valueOf(count)));
            knownItems = Math.addExact(knownItems, count);
        }
        return new InventoryResult(total, knownItems, unknown);
    }

    public synchronized List<PriceAlert> priceAlerts() {
        return List.copyOf(priceAlerts);
    }

    public synchronized void addPriceAlert(String itemId, BigDecimal ceilingUnitPrice) {
        String id = canonicalItemId(itemId);
        if (id.isEmpty() || id.length() > MAX_ITEM_NAME
                || ceilingUnitPrice == null || ceilingUnitPrice.signum() < 0) {
            throw new IllegalArgumentException("Enter an item ID and a non-negative price ceiling.");
        }
        priceAlerts.removeIf(alert -> alert.itemId().equals(id));
        priceAlerts.add(0, new PriceAlert(id, ceilingUnitPrice, Instant.now().toString(), "", null));
        if (priceAlerts.size() > 100) priceAlerts.remove(priceAlerts.size() - 1);
        latest(id).filter(quote -> quote.unitPrice().compareTo(ceilingUnitPrice) <= 0)
                .ifPresent(this::triggerMatchingAlerts);
        save();
    }

    public synchronized void removePriceAlert(String itemId) {
        String id = normalizeQuery(itemId);
        priceAlerts.removeIf(alert -> alert.itemId().equals(id));
        save();
    }

    public synchronized void clearTriggeredAlerts() {
        priceAlerts.removeIf(PriceAlert::triggered);
        save();
    }

    public synchronized void clearAllPriceAlerts() {
        priceAlerts.clear();
        save();
    }

    private void triggerMatchingAlerts(Quote quote) {
        for (int index = 0; index < priceAlerts.size(); index++) {
            PriceAlert alert = priceAlerts.get(index);
            if (!alert.triggered() && canonicalItemId(alert.itemId()).equals(canonicalItemId(quote.itemId()))
                    && quote.unitPrice().compareTo(alert.ceilingUnitPrice()) <= 0) {
                priceAlerts.set(index, new PriceAlert(alert.itemId(), alert.ceilingUnitPrice(),
                        alert.createdAt(), Instant.now().toString(), quote.unitPrice()));
            }
        }
    }

    /** Returns a measured seven-day change only when an older sample exists at or before the cutoff. */
    public synchronized Optional<BigDecimal> changeOverSevenDays(String itemId) {
        String id = canonicalItemId(itemId);
        List<Quote> matching = quotes.stream().filter(q -> canonicalItemId(q.itemId()).equals(id)).toList();
        if (matching.size() < 2) return Optional.empty();
        Instant cutoff = Instant.now().minusSeconds(7L * 24L * 60L * 60L);
        Quote latestQuote = matching.get(0);
        Quote baseline = matching.stream()
                .filter(q -> {
                    try {
                        return !Instant.parse(q.observedAt()).isAfter(cutoff);
                    } catch (RuntimeException ex) {
                        return false;
                    }
                }).findFirst().orElse(null);
        if (baseline == null || baseline.unitPrice().signum() == 0) return Optional.empty();
        BigDecimal change = latestQuote.unitPrice().subtract(baseline.unitPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(baseline.unitPrice(), 2, RoundingMode.HALF_UP);
        return Optional.of(change);
    }

    public synchronized void clearHistory() {
        quotes.clear();
        save();
    }

    public synchronized int quoteCount() {
        return quotes.size();
    }

    private synchronized void save() {
        normalize();
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save ECO+ economy data.", exception);
        }
    }

    private void normalize() {
        if (quotes == null) quotes = new ArrayList<>();
        if (priceAlerts == null) priceAlerts = new ArrayList<>();
        quotes.removeIf(q -> q == null);
        priceAlerts.removeIf(alert -> alert == null || alert.itemId() == null
                || alert.ceilingUnitPrice() == null);
        if (quotes.size() > MAX_QUOTES) quotes.subList(MAX_QUOTES, quotes.size()).clear();
    }

    private static String canonicalItemId(String value) {
        String id = normalizeQuery(value);
        if (id.isEmpty()) return "";
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String normalizeQuery(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
