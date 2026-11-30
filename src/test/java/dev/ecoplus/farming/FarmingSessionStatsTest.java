package dev.ecoplus.farming;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class FarmingSessionStatsTest {
    @Test void tracksSessionRevenueAndRollingRate() {
        FarmingSessionStats stats = new FarmingSessionStats();
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        stats.start(start);
        stats.recordPayout(new BigDecimal("1200"), 64, start.plusSeconds(60));
        assertEquals(new BigDecimal("1200"), stats.sessionRevenue());
        assertEquals(64, stats.itemsSold());
        assertEquals(new BigDecimal("72000.00"),
                stats.rollingRevenuePerHour(start.plusSeconds(60), Duration.ofMinutes(1)));
    }
}
