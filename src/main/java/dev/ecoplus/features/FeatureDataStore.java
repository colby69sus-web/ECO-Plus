package dev.ecoplus.features;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Small local-first store for ECO+ feature preferences and manually verified records. */
public final class FeatureDataStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static FeatureDataStore current;

    public boolean streamerEnabled = true;
    public boolean chatSafetyEnabled = true;
    public boolean extrasEnabled = true;
    public boolean farmingEnabled = true;
    public boolean chatFilterEnabled = false;
    public boolean farmingSessionActive = false;
    public boolean auctionActive = false;
    public boolean giveawayOpen = false;
    public String giveawayWinner = "";
    public long farmingStartedAtEpochMillis = 0;
    public long farmingElapsedMillis = 0;
    public String auctionItem = "";
    public BigDecimal auctionCurrentBid = BigDecimal.ZERO;
    public String auctionHighestBidder = "";
    public BigDecimal farmingRevenue = BigDecimal.ZERO;
    public long farmingItems = 0;
    public long farmingPayoutCount = 0;
    public List<String> tasks = new ArrayList<>();
    public List<String> blockedWords = new ArrayList<>();
    public List<String> giveawayParticipants = new ArrayList<>();
    public List<String> recentAlerts = new ArrayList<>();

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

    private void normalize() {
        if (tasks == null) tasks = new ArrayList<>();
        if (blockedWords == null) blockedWords = new ArrayList<>();
        if (giveawayParticipants == null) giveawayParticipants = new ArrayList<>();
        if (recentAlerts == null) recentAlerts = new ArrayList<>();
        if (auctionCurrentBid == null) auctionCurrentBid = BigDecimal.ZERO;
        if (farmingRevenue == null) farmingRevenue = BigDecimal.ZERO;
        if (auctionItem == null) auctionItem = "";
        if (auctionHighestBidder == null) auctionHighestBidder = "";
        if (giveawayWinner == null) giveawayWinner = "";
        while (tasks.size() > 100) tasks.remove(0);
        while (blockedWords.size() > 100) blockedWords.remove(0);
        while (giveawayParticipants.size() > 500) giveawayParticipants.remove(0);
        while (recentAlerts.size() > 50) recentAlerts.remove(0);
    }
}
