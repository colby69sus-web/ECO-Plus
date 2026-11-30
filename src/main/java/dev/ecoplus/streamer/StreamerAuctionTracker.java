package dev.ecoplus.streamer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Local auction ledger. It records manually verified bids and never sends payments or commands. */
public final class StreamerAuctionTracker {
    private String itemName;
    private Instant startedAt;
    private BigDecimal startingBid;
    private final List<Bid> bids = new ArrayList<>();
    private boolean active;

    public synchronized void start(String itemName, BigDecimal startingBid, Instant now) {
        if (active) throw new IllegalStateException("An auction is already active.");
        if (itemName == null || itemName.isBlank()) throw new IllegalArgumentException("Item name is required.");
        if (startingBid == null || startingBid.signum() < 0) throw new IllegalArgumentException("Starting bid must be non-negative.");
        this.itemName = itemName.trim();
        this.startingBid = startingBid;
        this.startedAt = now;
        this.bids.clear();
        this.active = true;
    }

    public synchronized void recordVerifiedBid(String bidder, BigDecimal amount, Instant now) {
        if (!active) throw new IllegalStateException("No active auction.");
        if (bidder == null || bidder.isBlank()) throw new IllegalArgumentException("Bidder is required.");
        if (amount == null || amount.compareTo(currentBid()) <= 0) {
            throw new IllegalArgumentException("A bid must exceed the current bid.");
        }
        bids.add(new Bid(bidder.trim(), amount, now));
    }

    public synchronized void finish() { active = false; }
    public synchronized boolean active() { return active; }
    public synchronized String itemName() { return itemName; }
    public synchronized Instant startedAt() { return startedAt; }
    public synchronized BigDecimal currentBid() {
        return bids.isEmpty() ? (startingBid == null ? BigDecimal.ZERO : startingBid)
                : bids.get(bids.size() - 1).amount();
    }
    public synchronized List<Bid> bids() { return List.copyOf(bids); }

    public record Bid(String bidder, BigDecimal amount, Instant time) {}
}
