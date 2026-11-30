package dev.ecoplus.farming;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

/** Tracks explicitly parsed payout events; parsing server-specific chat is an adapter responsibility. */
public final class FarmingSessionStats {
    private final Deque<Payout> payouts = new ArrayDeque<>();
    private Instant sessionStarted;
    private Instant lastActivity;
    private long activeSeconds;
    private long itemsSold;
    private BigDecimal sessionRevenue = BigDecimal.ZERO;
    private boolean running;

    public synchronized void start(Instant now) {
        if (running) return;
        running = true;
        sessionStarted = now;
        lastActivity = now;
    }

    public synchronized void stop(Instant now) {
        if (!running) return;
        accrueActiveTime(now);
        running = false;
    }

    public synchronized void recordPayout(BigDecimal amount, long itemCount, Instant now) {
        if (amount == null || amount.signum() < 0 || itemCount < 0) {
            throw new IllegalArgumentException("Payout and item count must be non-negative.");
        }
        payouts.addLast(new Payout(amount, itemCount, now));
        sessionRevenue = sessionRevenue.add(amount);
        itemsSold = Math.addExact(itemsSold, itemCount);
        if (running) {
            accrueActiveTime(now);
            lastActivity = now;
        }
        prune(now);
    }

    public synchronized BigDecimal sessionRevenue() { return sessionRevenue; }
    public synchronized long itemsSold() { return itemsSold; }
    public synchronized long activeSeconds(Instant now) {
        return activeSeconds + (running && lastActivity != null
                ? Math.max(0, Duration.between(lastActivity, now).getSeconds()) : 0);
    }

    /** Rolling hourly rate based only on the actual observation window. */
    public synchronized BigDecimal rollingRevenuePerHour(Instant now, Duration window) {
        if (window == null || window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("A positive rolling window is required.");
        }
        Instant cutoff = now.minus(window);
        BigDecimal revenue = BigDecimal.ZERO;
        for (Payout payout : payouts) {
            if (!payout.time().isBefore(cutoff) && !payout.time().isAfter(now)) {
                revenue = revenue.add(payout.amount());
            }
        }
        long seconds = Math.max(1, Duration.between(cutoff, now).getSeconds());
        return revenue.multiply(BigDecimal.valueOf(3600))
                .divide(BigDecimal.valueOf(seconds), 2, RoundingMode.HALF_UP);
    }

    private void accrueActiveTime(Instant now) {
        if (lastActivity != null) {
            activeSeconds = Math.addExact(activeSeconds,
                    Math.max(0, Duration.between(lastActivity, now).getSeconds()));
        }
        lastActivity = now;
    }

    private void prune(Instant now) {
        Instant cutoff = now.minus(Duration.ofHours(24));
        while (!payouts.isEmpty() && payouts.peekFirst().time().isBefore(cutoff)) {
            payouts.removeFirst();
        }
    }

    private record Payout(BigDecimal amount, long items, Instant time) {}
}
