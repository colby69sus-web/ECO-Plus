package dev.ecoplus.features;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small local-first store for ECO+ feature preferences and manually verified records. */
public final class FeatureDataStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static FeatureDataStore current;

    public boolean streamerEnabled = true;
    public boolean chatSafetyEnabled = true;
    public boolean extrasEnabled = true;
    public boolean farmingEnabled = true;
    public boolean chatFilterEnabled = false;
    public boolean chatHideMatchesEnabled = false;
    public boolean secondChatEnabled = false;
    public boolean farmingSessionActive = false;
    public boolean auctionActive = false;
    public long auctionStartedAtEpochMillis = 0;
    public boolean giveawayOpen = false;
    public boolean economyHudEnabled = false;
    public boolean durabilityWarningsEnabled = false;
    public int durabilityWarningPercent = 15;
    public int economyHudX = 12;
    public int economyHudY = 45;
    public String economyHudItemId = "";
    public boolean minuteTestActive = false;
    public long minuteTestStartedAtEpochMillis = 0;
    public long minuteTestAccumulatedMillis = 0;
    public long minuteTestLastTickEpochMillis = 0;
    public long minuteTestStartingItems = 0;
    public BigDecimal minuteTestStartingRevenue = BigDecimal.ZERO;
    public String giveawayWinner = "";
    public long farmingStartedAtEpochMillis = 0;
    public long farmingElapsedMillis = 0;
    public String auctionItem = "";
    public BigDecimal auctionCurrentBid = BigDecimal.ZERO;
    public String auctionHighestBidder = "";
    public BigDecimal farmingRevenue = BigDecimal.ZERO;
    public BigDecimal farmingLifetimeRevenue = BigDecimal.ZERO;
    public BigDecimal donationTotal = BigDecimal.ZERO;
    public long farmingItems = 0;
    public long farmingPayoutCount = 0;
    public List<String> tasks = new ArrayList<>();
    public List<String> blockedWords = new ArrayList<>();
    public List<String> giveawayParticipants = new ArrayList<>();
    /** timestamp|bidder|amount for manually verified auction bids. */
    public List<String> auctionBids = new ArrayList<>();
    public List<String> recentAlerts = new ArrayList<>();
    public List<String> recentChatMessages = new ArrayList<>();
    public List<String> minuteTestResults = new ArrayList<>();
    /** timestamp|amount|items for verified payouts; retained across client restarts. */
    public List<String> farmingPayoutEvents = new ArrayList<>();
    public List<String> donationHistory = new ArrayList<>();
    public List<String> reminders = new ArrayList<>();
    public List<String> waypoints = new ArrayList<>();
    /** Per-tile state for the searchable feature directory; missing keys default to enabled. */
    public Map<String, Boolean> featureToggles = new LinkedHashMap<>();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("ecoplus-features.json");
    }

    public static synchronized FeatureDataStore get() {
        if (current != null) return current;
        Path path = path();
        if (Files.exists(path)) {
            try {
                FeatureDataStore loaded = GSON.fromJson(Files.readString(path), FeatureDataStore.class);
                if (loaded != null) {
                    loaded.normalize();
                    current = loaded;
                    return current;
                }
            } catch (Exception ignored) {
                // Keep defaults if the file is damaged; never prevent Minecraft from starting.
            }
        }
        current = new FeatureDataStore();
        current.normalize();
        return current;
    }

    public synchronized void save() {
        normalize();
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save ECO+ feature data.", exception);
        }
    }

    public synchronized boolean isFeatureEnabled(String key) {
        if (key == null || key.isBlank()) return true;
        return featureToggles == null || featureToggles.getOrDefault(key, true);
    }

    public synchronized void setFeatureEnabled(String key, boolean enabled) {
        if (key == null || !key.matches("[a-z0-9-]{1,64}")) {
            throw new IllegalArgumentException("Invalid feature key.");
        }
        if (featureToggles == null) featureToggles = new LinkedHashMap<>();
        featureToggles.put(key, enabled);
        if (!enabled && (key.equals("session-statistics") || key.equals("minute-test"))) {
            if (key.equals("session-statistics") && farmingSessionActive) {
                farmingElapsedMillis += Math.max(0,
                        System.currentTimeMillis() - farmingStartedAtEpochMillis);
                farmingSessionActive = false;
                farmingStartedAtEpochMillis = 0;
            }
            if (minuteTestActive) {
                minuteTestActive = false;
                minuteTestStartedAtEpochMillis = 0;
                minuteTestAccumulatedMillis = 0;
                minuteTestLastTickEpochMillis = 0;
            }
        }
        save();
    }

    public synchronized void addReminder(String text, long delayMinutes, boolean daily) {
        String safeText = text == null ? "" : text.trim().replace("|", "/");
        if (safeText.isBlank() || safeText.length() > 120
                || delayMinutes < 1 || delayMinutes > 10080) {
            throw new IllegalArgumentException("Reminder text and delay are invalid.");
        }
        long due = Math.addExact(System.currentTimeMillis(),
                Math.multiplyExact(delayMinutes, 60_000L));
        reminders.add(0, due + "|" + daily + "|" + safeText);
        while (reminders.size() > 100) reminders.remove(reminders.size() - 1);
        save();
    }

    /** Records a payout that the player has explicitly verified in the server UI/chat. */
    public synchronized void recordVerifiedPayout(BigDecimal amount, long itemCount, long nowEpochMillis) {
        if (amount == null || amount.signum() < 0 || itemCount < 0) {
            throw new IllegalArgumentException("Payout and item count must be non-negative.");
        }
        farmingRevenue = farmingRevenue.add(amount);
        farmingLifetimeRevenue = farmingLifetimeRevenue.add(amount);
        farmingItems = Math.addExact(farmingItems, itemCount);
        farmingPayoutCount = Math.addExact(farmingPayoutCount, 1);
        farmingPayoutEvents.add(0, nowEpochMillis + "|" + amount.toPlainString() + "|" + itemCount);
        while (farmingPayoutEvents.size() > 2000) farmingPayoutEvents.remove(farmingPayoutEvents.size() - 1);
        save();
    }

    public synchronized BigDecimal farmingRevenueLast24Hours(long nowEpochMillis) {
        long cutoff = nowEpochMillis - 24L * 60L * 60L * 1000L;
        BigDecimal total = BigDecimal.ZERO;
        for (String raw : farmingPayoutEvents) {
            String[] parts = raw == null ? new String[0] : raw.split("\\|", 3);
            if (parts.length != 3) continue;
            try {
                long timestamp = Long.parseLong(parts[0]);
                if (timestamp >= cutoff && timestamp <= nowEpochMillis) total = total.add(new BigDecimal(parts[1]));
            } catch (RuntimeException ignored) {
                // Ignore malformed legacy rows without losing valid history.
            }
        }
        return total;
    }

    public synchronized long farmingItemsLast24Hours(long nowEpochMillis) {
        long cutoff = nowEpochMillis - 24L * 60L * 60L * 1000L;
        long total = 0;
        for (String raw : farmingPayoutEvents) {
            String[] parts = raw == null ? new String[0] : raw.split("\\|", 3);
            if (parts.length != 3) continue;
            try {
                long timestamp = Long.parseLong(parts[0]);
                if (timestamp >= cutoff && timestamp <= nowEpochMillis) total = Math.addExact(total, Long.parseLong(parts[2]));
            } catch (RuntimeException ignored) {
                // Ignore malformed legacy rows.
            }
        }
        return total;
    }

    public synchronized void toggleMinuteTest(long nowEpochMillis) {
        if (minuteTestActive) {
            minuteTestActive = false;
            minuteTestStartedAtEpochMillis = 0;
            minuteTestAccumulatedMillis = 0;
            minuteTestLastTickEpochMillis = 0;
        } else {
            minuteTestActive = true;
            minuteTestStartedAtEpochMillis = nowEpochMillis;
            minuteTestAccumulatedMillis = 0;
            minuteTestLastTickEpochMillis = nowEpochMillis;
            minuteTestStartingRevenue = farmingRevenue == null ? BigDecimal.ZERO : farmingRevenue;
            minuteTestStartingItems = farmingItems;
        }
        save();
    }

    /** Counts only time while the user's farming session is running. */
    public synchronized boolean tickMinuteTest(long nowEpochMillis) {
        if (!minuteTestActive) return false;
        if (!farmingEnabled || !isFeatureEnabled("minute-test")) {
            cancelMinuteTest();
            return false;
        }
        if (minuteTestLastTickEpochMillis > 0 && farmingSessionActive) {
            long tickDelta = nowEpochMillis - minuteTestLastTickEpochMillis;
            // Ignore stalls, pauses, and time spent outside the running client loop.
            if (tickDelta > 0 && tickDelta <= 250) {
                minuteTestAccumulatedMillis = Math.addExact(minuteTestAccumulatedMillis, tickDelta);
            }
        }
        minuteTestLastTickEpochMillis = nowEpochMillis;
        if (minuteTestAccumulatedMillis < 60_000L) return false;

        BigDecimal startRevenue = minuteTestStartingRevenue == null ? BigDecimal.ZERO : minuteTestStartingRevenue;
        BigDecimal earned = farmingRevenue.subtract(startRevenue);
        if (earned.signum() < 0) earned = BigDecimal.ZERO;
        long items = Math.max(0, farmingItems - minuteTestStartingItems);
        minuteTestResults.add(0, java.time.Instant.ofEpochMilli(nowEpochMillis)
                + " | 60s active session: " + earned.toPlainString() + " revenue, " + items + " items");
        while (minuteTestResults.size() > 50) minuteTestResults.remove(minuteTestResults.size() - 1);
        minuteTestActive = false;
        minuteTestStartedAtEpochMillis = 0;
        minuteTestAccumulatedMillis = 0;
        minuteTestLastTickEpochMillis = 0;
        save();
        return true;
    }

    public synchronized void cancelMinuteTest() {
        minuteTestActive = false;
        minuteTestStartedAtEpochMillis = 0;
        minuteTestAccumulatedMillis = 0;
        minuteTestLastTickEpochMillis = 0;
        save();
    }

    private void normalize() {
        if (tasks == null) tasks = new ArrayList<>();
        if (blockedWords == null) blockedWords = new ArrayList<>();
        if (giveawayParticipants == null) giveawayParticipants = new ArrayList<>();
        if (recentAlerts == null) recentAlerts = new ArrayList<>();
        if (recentChatMessages == null) recentChatMessages = new ArrayList<>();
        if (minuteTestResults == null) minuteTestResults = new ArrayList<>();
        if (auctionBids == null) auctionBids = new ArrayList<>();
        if (farmingPayoutEvents == null) farmingPayoutEvents = new ArrayList<>();
        if (donationHistory == null) donationHistory = new ArrayList<>();
        if (reminders == null) reminders = new ArrayList<>();
        if (waypoints == null) waypoints = new ArrayList<>();
        if (featureToggles == null) featureToggles = new LinkedHashMap<>();
        if (auctionCurrentBid == null) auctionCurrentBid = BigDecimal.ZERO;
        if (farmingRevenue == null) farmingRevenue = BigDecimal.ZERO;
        if (farmingLifetimeRevenue == null) farmingLifetimeRevenue = BigDecimal.ZERO;
        if (donationTotal == null) donationTotal = BigDecimal.ZERO;
        if (minuteTestStartingRevenue == null) minuteTestStartingRevenue = BigDecimal.ZERO;
        if (auctionItem == null) auctionItem = "";
        if (auctionHighestBidder == null) auctionHighestBidder = "";
        if (giveawayWinner == null) giveawayWinner = "";
        if (economyHudItemId == null) economyHudItemId = "";
        durabilityWarningPercent = Math.max(1, Math.min(50, durabilityWarningPercent));
        economyHudX = Math.max(0, Math.min(2000, economyHudX));
        economyHudY = Math.max(0, Math.min(1200, economyHudY));
        while (tasks.size() > 100) tasks.remove(0);
        while (blockedWords.size() > 100) blockedWords.remove(0);
        while (giveawayParticipants.size() > 500) giveawayParticipants.remove(0);
        while (recentAlerts.size() > 50) recentAlerts.remove(0);
        while (recentChatMessages.size() > 100) recentChatMessages.remove(0);
        while (minuteTestResults.size() > 50) minuteTestResults.remove(minuteTestResults.size() - 1);
        while (auctionBids.size() > 100) auctionBids.remove(auctionBids.size() - 1);
        while (farmingPayoutEvents.size() > 2000) farmingPayoutEvents.remove(farmingPayoutEvents.size() - 1);
        while (donationHistory.size() > 100) donationHistory.remove(donationHistory.size() - 1);
        while (reminders.size() > 100) reminders.remove(reminders.size() - 1);
        while (waypoints.size() > 100) waypoints.remove(0);
    }
}
