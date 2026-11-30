package dev.ecoplus.economy;

import java.time.Instant;
import java.util.List;

public record EconomyObservation(
        String command,
        String rawMessage,
        Instant receivedAt,
        List<String> numberCandidates
) {
    public EconomyObservation {
        numberCandidates = List.copyOf(numberCandidates);
    }
}
