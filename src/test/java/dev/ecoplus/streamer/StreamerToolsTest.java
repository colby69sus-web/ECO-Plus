package dev.ecoplus.streamer;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class StreamerToolsTest {
    @Test void recordsOnlyIncreasingManuallyVerifiedBids() {
        StreamerAuctionTracker tracker = new StreamerAuctionTracker();
        tracker.start("Diamond Block", new BigDecimal("100"), Instant.EPOCH);
        tracker.recordVerifiedBid("PlayerA", new BigDecimal("150"), Instant.EPOCH.plusSeconds(1));
        assertEquals(new BigDecimal("150"), tracker.currentBid());
        assertThrows(IllegalArgumentException.class,
                () -> tracker.recordVerifiedBid("PlayerB", new BigDecimal("140"), Instant.EPOCH.plusSeconds(2)));
    }
    @Test void giveawayRosterAcceptsUniqueFreeParticipants() {
        GiveawayRoster roster = new GiveawayRoster();
        roster.open();
        assertTrue(roster.join("PlayerA"));
        assertFalse(roster.join("PlayerA"));
        assertEquals(1, roster.size());
    }
}
