package dev.ecoplus.chat;

import java.util.Locale;
import java.util.Set;

/** Explains potentially sensitive commands; never intercepts or sends them. */
public final class ChatSafetyGuard {
    public enum Risk { NONE, PAYMENT, TELEPORT }

    private static final Set<String> PAYMENT = Set.of("pay");
    private static final Set<String> TELEPORT = Set.of("tpa", "tpahere", "tpaccept", "tpacceptall");

    private ChatSafetyGuard() {}

    public static Risk inspectCommand(String command) {
        if (command == null) return Risk.NONE;
        String trimmed = command.trim().toLowerCase(Locale.ROOT);
        if (!trimmed.startsWith("/")) return Risk.NONE;
        String[] parts = trimmed.substring(1).split("\\s+", 2);
        if (parts.length == 0) return Risk.NONE;
        if (PAYMENT.contains(parts[0])) return Risk.PAYMENT;
        if (TELEPORT.contains(parts[0])) return Risk.TELEPORT;
        return Risk.NONE;
    }

    public static String explanation(Risk risk) {
        return switch (risk) {
            case PAYMENT -> "Check the recipient and amount before sending a payment.";
            case TELEPORT -> "Verify who sent the request and where it may take you.";
            case NONE -> "";
        };
    }
}
