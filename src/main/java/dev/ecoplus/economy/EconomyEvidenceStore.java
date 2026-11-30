package dev.ecoplus.economy;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

public final class EconomyEvidenceStore {
    private static final int MAX_OBSERVATIONS = 40;
    private static final int MAX_MESSAGES = 30;
    private static final int MAX_WORTH_CANDIDATES = 50;
    private static final int MAX_WORTH_RESPONSE_LINES = 20;
    private static final long COMMAND_WINDOW_SECONDS = 25;
    private static final Deque<EconomyObservation> OBSERVATIONS = new ArrayDeque<>();
    private static final Deque<String> RECENT_MESSAGES = new ArrayDeque<>();
    private static final Deque<WorthPriceObservation> WORTH_CANDIDATES = new ArrayDeque<>();
    private static String pendingCommand = "";
    private static Instant pendingSince = Instant.EPOCH;
    private static int pendingMessageCount = 0;

    public record WorthPriceObservation(
            String command,
            EconomyParser.PotentialPrice candidate,
            String rawMessage,
            Instant receivedAt
    ) { }

    private EconomyEvidenceStore() {
    }

    public static synchronized void recordCommand(String rawCommand) {
        if (rawCommand == null) return;
        String command = rawCommand.trim();
        if (command.startsWith("/")) command = command.substring(1);
        String root = command.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        if (!List.of("worth", "ah", "auction", "bal", "balance", "baltop", "shop", "sell", "price")
                .contains(root)) {
            return;
        }

        pendingCommand = "/" + command;
        pendingSince = Instant.now();
        pendingMessageCount = 0;
        addObservation(pendingCommand, "Player issued economy command; response not received yet.", pendingSince);
    }

    public static synchronized void recordServerMessage(String message, String channel) {
        if (message == null || message.isBlank() || pendingCommand.isBlank()) return;
        Instant now = Instant.now();
        if (now.minusSeconds(COMMAND_WINDOW_SECONDS).isAfter(pendingSince)) {
            pendingCommand = "";
            pendingSince = Instant.EPOCH;
            pendingMessageCount = 0;
            return;
        }

        // Capture only the bounded response window after an economy command.
        // Ordinary chat and unrelated server messages are never added here.
        String normalized = message.trim();
        RECENT_MESSAGES.addLast("[" + channel + "] " + normalized);
        while (RECENT_MESSAGES.size() > MAX_MESSAGES) RECENT_MESSAGES.removeFirst();
        String responseCommand = pendingCommand;
        boolean worthResponse = responseCommand.equals("/worth")
                || responseCommand.toLowerCase(Locale.ROOT).startsWith("/worth ");
        addObservation(responseCommand, normalized, now);
        pendingMessageCount++;

        if (worthResponse) {
            EconomyParser.parseSimpleWorthLine(normalized).ifPresent(candidate -> {
                WORTH_CANDIDATES.addFirst(new WorthPriceObservation(
                        responseCommand, candidate, normalized, now
                ));
                while (WORTH_CANDIDATES.size() > MAX_WORTH_CANDIDATES) {
                    WORTH_CANDIDATES.removeLast();
                }
            });
        }

        // Ordinary commands are expected to return a single response. /worth
        // may print a bounded list, so it alone receives a capped multi-line window.
        if (!worthResponse || pendingMessageCount >= MAX_WORTH_RESPONSE_LINES) {
            pendingCommand = "";
            pendingSince = Instant.EPOCH;
            pendingMessageCount = 0;
        }
    }

    private static void addObservation(String command, String message, Instant timestamp) {
        OBSERVATIONS.addLast(new EconomyObservation(
                command,
                message,
                timestamp,
                EconomyParser.numberCandidates(message)
        ));
        while (OBSERVATIONS.size() > MAX_OBSERVATIONS) OBSERVATIONS.removeFirst();
    }

    public static synchronized List<EconomyObservation> recentObservations() {
        return List.copyOf(OBSERVATIONS);
    }

    /** Candidates remain unverified until the player explicitly confirms them. */
    public static synchronized List<WorthPriceObservation> worthCandidates() {
        return List.copyOf(WORTH_CANDIDATES);
    }

    public static synchronized void removeWorthCandidate(WorthPriceObservation observation) {
        WORTH_CANDIDATES.remove(observation);
    }

    public static synchronized void clearWorthCandidates() {
        WORTH_CANDIDATES.clear();
    }

    public static synchronized void clear() {
        OBSERVATIONS.clear();
        RECENT_MESSAGES.clear();
        WORTH_CANDIDATES.clear();
        pendingCommand = "";
        pendingSince = Instant.EPOCH;
        pendingMessageCount = 0;
    }

    public static synchronized String promptContext() {
        if (OBSERVATIONS.isEmpty() && RECENT_MESSAGES.isEmpty()) {
            return "No economy command output or recent server messages have been captured.";
        }

        StringBuilder text = new StringBuilder();
        text.append("Captured economy observations (raw server text; numeric tokens are candidates, not parsed facts):\n");
        for (EconomyObservation observation : OBSERVATIONS) {
            text.append("- ")
                    .append(observation.receivedAt())
                    .append(" after ")
                    .append(observation.command())
                    .append(": ")
                    .append(observation.rawMessage());
            if (!observation.numberCandidates().isEmpty()) {
                text.append(" [number candidates: ")
                        .append(String.join(", ", observation.numberCandidates()))
                        .append("]");
            }
            text.append('\n');
        }

        text.append("Recent visible messages:\n");
        for (String message : RECENT_MESSAGES) {
            text.append("- ").append(message).append('\n');
        }
        text.append("Strictly parsed /worth price rows are still unverified until the player confirms them in the Worth Import screen.\n");
        return text.toString();
    }
}
