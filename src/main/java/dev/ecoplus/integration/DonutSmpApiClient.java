package dev.ecoplus.integration;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ecoplus.config.AssistantConfig;
import dev.ecoplus.economy.MarketAnalysis;
import dev.ecoplus.economy.PriceQuote;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;

public final class DonutSmpApiClient {
    private static final String BASE_URL = "https://api.donutsmp.net/v1";
    private static final int MAX_PAGES_PER_QUERY = 5;
    private static final long CACHE_SECONDS = 30;
    private static final Map<String, CacheEntry> CACHE = new ConcurrentHashMap<>();

    private final AssistantConfig config;
    private final HttpClient httpClient;

    public DonutSmpApiClient(AssistantConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    public boolean hasApiKey() {
        return apiKey().length() > 0;
    }

    public CompletableFuture<String> fetchPlayerStats(String username) {
        String key = apiKey();
        if (key.isEmpty()) {
            return CompletableFuture.completedFuture(missingKeyEvidence());
        }
        if (username == null || !username.matches("[A-Za-z0-9_]{1,16}")) {
            return CompletableFuture.completedFuture(
                    "DonutSMP player balance is unavailable because no valid in-game player name was captured."
            );
        }

        URI uri = URI.create(BASE_URL + "/stats/" + username);
        return authorizedGet(uri, key)
                .thenApply(body -> parsePlayerStats(username, body))
                .exceptionally(error -> "DonutSMP player stats API request failed: "
                        + readableError(error));
    }

    public CompletableFuture<String> fetchMoneyLeaderboard(int page) {
        String key = apiKey();
        if (key.isEmpty()) {
            return CompletableFuture.completedFuture(missingKeyEvidence());
        }

        int safePage = Math.max(1, Math.min(10, page));
        URI uri = URI.create(BASE_URL + "/leaderboards/money/" + safePage);
        return authorizedGet(uri, key)
                .thenApply(body -> parseMoneyLeaderboard(body, safePage))
                .exceptionally(error -> "DonutSMP money leaderboard API request failed: "
                        + readableError(error));
    }

    static String parsePlayerStats(String username, String responseBody) {
        JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
        validateApiStatus(root);
        if (!root.has("result") || !root.get("result").isJsonObject()) {
            throw new IllegalArgumentException("Missing player stats result object.");
        }

        JsonObject stats = root.getAsJsonObject("result");
        String money = stringValue(stats, "money", "Unavailable");
        String shards = stringValue(stats, "shards", "Unavailable");
        String madeFromSell = stringValue(stats, "money_made_from_sell", "Unavailable");
        String spentOnShop = stringValue(stats, "money_spent_on_shop", "Unavailable");

        return "DONUTSMP OFFICIAL PLAYER STATS API DATA\n"
                + "Player: " + username + "\n"
                + "Current balance: $" + money + "\n"
                + "Shards: " + shards + "\n"
                + "Money made from sell: $" + madeFromSell + "\n"
                + "Money spent on shop: $" + spentOnShop + "\n"
                + "Fetched at: " + Instant.now() + "\n"
                + "Source: official DonutSMP player stats API.";
    }

    static String parseMoneyLeaderboard(String responseBody, int page) {
        JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
        validateApiStatus(root);
        JsonElement resultElement = root.get("result");
        if (resultElement == null || !resultElement.isJsonArray()) {
            throw new IllegalArgumentException("Missing leaderboard result array.");
        }

        JsonArray result = resultElement.getAsJsonArray();
        StringBuilder evidence = new StringBuilder();
        evidence.append("DONUTSMP OFFICIAL MONEY LEADERBOARD API DATA\n")
                .append("Page: ").append(page).append("\n")
                .append("Fetched at: ").append(Instant.now()).append("\n");
        if (result.size() == 0) {
            return evidence.append("The API returned no leaderboard entries for this page.").toString();
        }

        for (int index = 0; index < result.size() && index < 30; index++) {
            JsonElement entryElement = result.get(index);
            if (!entryElement.isJsonObject()) {
                continue;
            }

            JsonObject entry = entryElement.getAsJsonObject();
            String username = stringValue(entry, "username", "Unknown");
            String value = stringValue(entry, "value", "Unavailable");
            evidence.append(index + 1).append(". ")
                    .append(username).append(" — $")
                    .append(value).append("\n");
        }
        evidence.append("Source: official DonutSMP money leaderboard API.");
        return evidence.toString();
    }

    private CompletableFuture<String> authorizedGet(URI uri, String key) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(Math.min(25, config.requestTimeoutSeconds)))
                .header("Authorization", "Bearer " + key)
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() == 401) {
                        throw new CompletionException(new IllegalStateException(
                                "The DonutSMP API key was rejected. Generate a new key in game with /api."
                        ));
                    }
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        throw new CompletionException(new IllegalStateException(
                                "The DonutSMP API returned HTTP " + response.statusCode() + "."
                        ));
                    }
                    return response.body();
                });
    }

    private String missingKeyEvidence() {
        return "DonutSMP official API data was not requested because the "
                + config.donutApiKeyEnvironmentVariable
                + " environment variable is not set. A key can be created in game with /api.";
    }

    /**
     * Fetches normalized live Auction House rows for the economy workspace.
     * This is read-only and requires the user's own DONUTSMP_API_KEY environment variable.
     */
    public CompletableFuture<List<DonutAuctionListing>> fetchMarketListings(DonutMarketQuery query) {
        String key = apiKey();
        if (key.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "DONUTSMP_API_KEY is not set. Configure your own DonutSMP API key in the environment."
            ));
        }
        List<DonutAuctionListing> listings = new ArrayList<>();
        return fetchPage(key, query, 1, listings).thenApply(ignored -> List.copyOf(listings));
    }

    public CompletableFuture<String> fetchMarketEvidence(DonutMarketQuery query) {
        String search = query == null ? "" : safe(query.itemSearch());
        String sort = query == null ? "lowest_price" : safe(query.sort());
        String cacheKey = search.toLowerCase(Locale.ROOT) + "|" + sort;
        CacheEntry cached = CACHE.get(cacheKey);
        if (cached != null && Instant.now().isBefore(cached.expiresAt())) {
            return CompletableFuture.completedFuture(cached.evidence());
        }

        String key = apiKey();
        if (key.isEmpty()) {
            return CompletableFuture.completedFuture(
                    "DonutSMP official API data was not requested because the "
                            + config.donutApiKeyEnvironmentVariable
                            + " environment variable is not set. Do not invent Auction House data."
            );
        }

        List<DonutAuctionListing> listings = new ArrayList<>();
        return fetchPage(key, query, 1, listings)
                .thenApply(pagesFetched -> formatEvidence(query, listings, pagesFetched))
                .thenApply(evidence -> {
                    CACHE.put(cacheKey, new CacheEntry(
                            evidence,
                            Instant.now().plusSeconds(CACHE_SECONDS)
                    ));
                    return evidence;
                })
                .exceptionally(error -> "DonutSMP official Auction House API request failed: "
                        + readableError(error)
                        + ". No live listing data is available for this answer.");
    }

    private CompletableFuture<Integer> fetchPage(
            String key,
            DonutMarketQuery query,
            int page,
            List<DonutAuctionListing> accumulated
    ) {
        if (page > MAX_PAGES_PER_QUERY) {
            return CompletableFuture.completedFuture(MAX_PAGES_PER_QUERY);
        }

        JsonObject requestBody = new JsonObject();
        if (query != null && query.itemSearch() != null && !query.itemSearch().isBlank()) {
            requestBody.addProperty("search", query.itemSearch());
        }
        requestBody.addProperty(
                "sort",
                query == null || query.sort() == null || query.sort().isBlank()
                        ? "lowest_price"
                        : query.sort()
        );

        URI uri = URI.create(BASE_URL + "/auction/list/" + page);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(Math.min(25, config.requestTimeoutSeconds)))
                .header("Authorization", "Bearer " + key)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .method("GET", HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenCompose(response -> {
                    if (response.statusCode() == 401) {
                        return CompletableFuture.failedFuture(new IllegalStateException(
                                "The DonutSMP API key was rejected. Generate a new key in game with /api."
                        ));
                    }
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        return CompletableFuture.failedFuture(new IllegalStateException(
                                "The DonutSMP API returned HTTP " + response.statusCode() + "."
                        ));
                    }

                    List<DonutAuctionListing> currentPage;
                    try {
                        currentPage = parseListings(response.body());
                    } catch (RuntimeException exception) {
                        return CompletableFuture.failedFuture(new IllegalStateException(
                                "The DonutSMP API response did not match the documented Auction House format.",
                                exception
                        ));
                    }

                    accumulated.addAll(currentPage);
                    if (currentPage.isEmpty() || page == MAX_PAGES_PER_QUERY) {
                        return CompletableFuture.completedFuture(page);
                    }
                    return fetchPage(key, query, page + 1, accumulated);
                });
    }

    static List<DonutAuctionListing> parseListings(String responseBody) {
        JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
        validateApiStatus(root);

        JsonElement resultElement = root.get("result");
        if (resultElement == null || !resultElement.isJsonArray()) {
            throw new IllegalArgumentException("Missing result array.");
        }

        JsonArray result = resultElement.getAsJsonArray();
        List<DonutAuctionListing> listings = new ArrayList<>();
        for (JsonElement entryElement : result) {
            if (!entryElement.isJsonObject()) {
                continue;
            }

            try {
                JsonObject entry = entryElement.getAsJsonObject();
                if (!entry.has("item") || !entry.get("item").isJsonObject()
                        || !entry.has("price") || entry.get("price").isJsonNull()) {
                    continue;
                }

                JsonObject item = entry.getAsJsonObject("item");
                if (!item.has("id") || item.get("id").isJsonNull()
                        || !item.has("count") || item.get("count").isJsonNull()) {
                    // A missing quantity must not silently become a one-item listing.
                    continue;
                }

                String itemId = stringValue(item, "id", "").trim();
                long count = item.get("count").getAsLong();
                BigDecimal totalPrice = decimalValue(entry, "price");
                if (itemId.isBlank() || count <= 0 || totalPrice.signum() < 0) {
                    continue;
                }

                String displayName = stripFormatting(stringValue(item, "display_name", itemId)).trim();
                if (displayName.isBlank()) {
                    displayName = itemId;
                }

                String seller = entry.has("seller") && entry.get("seller").isJsonObject()
                        ? stringValue(entry.getAsJsonObject("seller"), "name", "Unknown")
                        : "Unknown";
                long timeLeft = numberValue(entry, "time_left", -1L);
                List<String> lore = new ArrayList<>();
                if (item.has("lore") && item.get("lore").isJsonArray()) {
                    for (JsonElement loreLine : item.getAsJsonArray("lore")) {
                        if (!loreLine.isJsonNull() && lore.size() < 8) {
                            String line = stripFormatting(loreLine.getAsString()).trim();
                            if (!line.isBlank()) {
                                lore.add(line);
                            }
                        }
                    }
                }

                String variantData = "";
                if (item.has("enchants") && !item.get("enchants").isJsonNull()) {
                    variantData += "enchants=" + item.get("enchants");
                }
                if (item.has("contents") && !item.get("contents").isJsonNull()) {
                    variantData += " contents=" + item.get("contents");
                }

                listings.add(new DonutAuctionListing(
                        itemId,
                        displayName,
                        count,
                        totalPrice,
                        seller,
                        timeLeft,
                        variantData,
                        lore
                ));
            } catch (RuntimeException malformedListing) {
                // Ignore malformed entries without discarding valid listings on the page.
            }
        }
        return List.copyOf(listings);
    }

    private static String formatEvidence(
            DonutMarketQuery query,
            List<DonutAuctionListing> listings,
            int pagesFetched
    ) {
        String search = query == null || query.itemSearch() == null || query.itemSearch().isBlank()
                ? "all items"
                : query.itemSearch();
        if (listings.isEmpty()) {
            return "DonutSMP official Auction House API returned no listings for search '"
                    + search + "' across " + pagesFetched + " page(s). Retrieved at " + Instant.now() + ".";
        }

        Map<String, List<PriceQuote>> groups = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        for (DonutAuctionListing listing : listings) {
            String key = listing.variantKey();
            names.putIfAbsent(key, listing.displayName() + " [" + listing.itemId() + "]");
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(
                    new PriceQuote(
                            key,
                            listing.totalPrice(),
                            listing.count(),
                            PriceQuote.Source.AUCTION_HOUSE,
                            listing.evidenceLine(),
                            Instant.now()
                    )
            );
        }

        StringBuilder evidence = new StringBuilder();
        evidence.append("DONUTSMP OFFICIAL AUCTION HOUSE API DATA\n")
                .append("Search: ").append(search).append('\n')
                .append("Pages fetched: ").append(pagesFetched)
                .append(" (maximum ").append(MAX_PAGES_PER_QUERY).append(")\n")
                .append("Listings returned: ").append(listings.size()).append('\n')
                .append("Fetched at: ").append(Instant.now()).append('\n')
                .append("Prices are current asking prices, not proof of completed sales.\n");

        int groupsWritten = 0;
        for (Map.Entry<String, List<PriceQuote>> group : groups.entrySet()) {
            if (groupsWritten >= 30) break;
            MarketAnalysis analysis = MarketAnalysis.analyze(
                    group.getKey(),
                    group.getValue(),
                    null
            ).orElse(null);
            if (analysis == null) continue;

            evidence.append("\nITEM VARIANT: ").append(names.get(group.getKey()))
                    .append("\nMatching listings: ").append(analysis.listingCount())
                    .append("\nCheapest unit price: $")
                    .append(analysis.cheapestListing().unitPrice().toPlainString())
                    .append("\nHighest unit price: $")
                    .append(analysis.highestListing().unitPrice().toPlainString())
                    .append("\nAverage listing unit price: $")
                    .append(analysis.averageListingUnitPrice().toPlainString())
                    .append("\nQuantity-weighted average unit price: $")
                    .append(analysis.volumeWeightedUnitPrice().toPlainString()).append('\n');
            groupsWritten++;
        }

        Comparator<DonutAuctionListing> byUnit = Comparator.comparing(DonutAuctionListing::unitPrice);
        if (query != null && "highest_price".equalsIgnoreCase(query.sort())) {
            byUnit = byUnit.reversed();
        }
        List<DonutAuctionListing> sorted = listings.stream()
                .sorted(byUnit)
                .limit(40)
                .toList();

        evidence.append("\nTOP RETURNED LISTINGS BY PRICE PER ITEM:\n");
        for (DonutAuctionListing listing : sorted) {
            evidence.append("- ").append(listing.evidenceLine()).append('\n');
        }
        if (pagesFetched == MAX_PAGES_PER_QUERY) {
            evidence.append("COVERAGE WARNING: the five-page request cap was reached. More listings may exist; "
                    + "statistics describe only the returned pages, not necessarily the entire Auction House.\n");
        }
        return evidence.toString();
    }

    private String apiKey() {
        String variable = config.donutApiKeyEnvironmentVariable == null
                ? "DONUTSMP_API_KEY"
                : config.donutApiKeyEnvironmentVariable.trim();
        if (variable.isEmpty()) variable = "DONUTSMP_API_KEY";
        String value = System.getenv(variable);
        return value == null ? "" : value.trim();
    }

    private static void validateApiStatus(JsonObject root) {
        if (root.has("status") && !root.get("status").isJsonNull()) {
            int apiStatus = root.get("status").getAsInt();
            if (apiStatus < 200 || apiStatus >= 300) {
                throw new IllegalArgumentException("API status " + apiStatus);
            }
        }
    }

    private static String stringValue(JsonObject object, String key, String fallback) {
        return object.has(key) && !object.get(key).isJsonNull()
                ? object.get(key).getAsString()
                : fallback;
    }

    private static long numberValue(JsonObject object, String key, long fallback) {
        return object.has(key) && !object.get(key).isJsonNull()
                ? object.get(key).getAsLong()
                : fallback;
    }

    private static BigDecimal decimalValue(JsonObject object, String key) {
        return object.get(key).getAsBigDecimal();
    }

    private static String stripFormatting(String text) {
        return text == null ? "" : text.replaceAll("(?i)§[0-9A-FK-ORX]", "");
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static String readableError(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? "Unknown API error" : cause.getMessage();
    }

    private record CacheEntry(String evidence, Instant expiresAt) {
    }
}
