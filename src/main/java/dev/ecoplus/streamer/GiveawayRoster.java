package dev.ecoplus.streamer;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Free-entry participant roster. ECO+ does not collect entry payments or sell chances. */
public final class GiveawayRoster {
    private final Set<String> participants = new LinkedHashSet<>();
    private boolean open;

    public synchronized void open() { participants.clear(); open = true; }
    public synchronized boolean join(String playerName) {
        if (!open || playerName == null || playerName.isBlank()) return false;
        return participants.add(playerName.trim());
    }
    public synchronized void close() { open = false; }
    public synchronized boolean isOpen() { return open; }
    public synchronized List<String> participants() { return List.copyOf(participants); }
    public synchronized int size() { return participants.size(); }
    public synchronized void clear() { participants.clear(); open = false; }
}
