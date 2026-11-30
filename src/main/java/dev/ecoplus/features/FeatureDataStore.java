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
    public boolean giveawayOpen = false;
    public boolean economyHudEnabled = false;
    public boolean durabilityWarningsEnabled = false;
    public int durabilityWarningPercent = 15;
    public int economyHudX = 12;
    public int economyHudY = 45;
    public String economyHudItemId = "";
    public boolean minuteTestActive = false;
    public long minuteTestStartedAtEpochMillis = 0;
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
    public List<String> recentAlerts = new ArrayList<>();
    public List<String> recentChatMessages = new ArrayList<>();
    public List<String> minuteTestResults = new ArrayList<>();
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

    public synchronized void toggleMinuteTest(long nowEpochMillis) {
        if (minuteTestActive) {
            minuteTestActive = false;
            minuteTestStartedAtEpochMillis = 0;
        } else {
            minuteTestActive = true;
            minuteTestStartedAtEpochMillis = nowEpochMillis;
            minuteTestStartingRevenue = farmingRevenue == null ? BigDecimal.ZERO : farmingRevenue;
        }
        save();
    }

    public synchronized boolean tickMinuteTest(long nowEpochMillis) {
        if (!minuteTestActive || nowEpochMillis - minuteTestStartedAtEpochMillis < 60_000L) {
            return false;
        }
        BigDecimal start = minuteTestStartingRevenue == null ? BigDecimal.ZERO : minuteTestStartingRevenue;
        BigDecimal earned = farmingRevenue.subtract(start);
        if (earned.signum() < 0) earned = BigDecimal.ZERO;
        minuteTestResults.add(0, java.time.Instant.ofEpochMilli(nowEpochMillis)
                + " | 60s verified payout: " + earned.toPlainString());
        while (minuteTestResults.size() > 50) minuteTestResults.remove(minuteTestResults.size() - 1);
        minuteTestActive = false;
        minuteTestStartedAtEpochMillis = 0;
        save();
        return true;
    }

    public synchronized void cancelMinuteTest() {
        minuteTestActive = false;
        minuteTestStartedAtEpochMillis = 0;
        save();
    }

    private void normalize() {
        if (tasks == null) tasks = new ArrayList<>();
        if (blockedWords == null) blockedWords = new ArrayList<>();
        if (giveawayParticipants == null) giveawayParticipants = new ArrayList<>();
        if (recentAlerts == null) recentAlerts = new ArrayList<>();
        if (recentChatMessages == null) recentChatMessages = new ArrayList<>();
        if (minuteTestResults == null) minuteTestResults = new ArrayList<>();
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
        while (donationHistory.size() > 100) donationHistory.remove(donationHistory.size() - 1);
        while (reminders.size() > 100) reminders.remove(reminders.size() - 1);
        while (waypoints.size() > 100) waypoints.remove(0);
    }
}
