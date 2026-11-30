package dev.ecoplus.chat;

import dev.ecoplus.features.FeatureDataStore;

/** Observes client-visible chat and outgoing command text without suppressing or executing anything. */
public final class ChatFeatureService {
    private ChatFeatureService() {}

    /**
     * Applies an explicitly enabled local phrase-hide rule before the message
     * reaches chat. Only user-entered phrases are matched; nothing is sent.
     */
    public static boolean shouldAllowMessage(String message) {
        if (message == null || message.isBlank()) return true;
        FeatureDataStore data = FeatureDataStore.get();
        if (!data.chatSafetyEnabled || !data.chatHideMatchesEnabled
                || !data.isFeatureEnabled("ad-phrase-filter")) return true;

        String normalized = message.toLowerCase(java.util.Locale.ROOT);
        for (String phrase : data.blockedWords) {
            if (phrase == null || phrase.isBlank()) continue;
            String rule = phrase.trim().toLowerCase(java.util.Locale.ROOT);
            if (rule.length() > 48 || !normalized.contains(rule)) continue;
            addAlert(data, "HIDDEN CHAT MATCH: " + compact(message));
            data.save();
            return false;
        }
        return true;
    }

    public static void onVisibleMessage(String message) {
        if (message == null || message.isBlank()) return;
        FeatureDataStore data = FeatureDataStore.get();
        boolean changed = false;
        if (data.chatSafetyEnabled && data.secondChatEnabled
                && data.isFeatureEnabled("second-chat-panel")) {
            data.recentChatMessages.add(0, java.time.Instant.now() + " | " + compact(message));
            while (data.recentChatMessages.size() > 100) {
                data.recentChatMessages.remove(data.recentChatMessages.size() - 1);
            }
            changed = true;
        }

        if (data.chatSafetyEnabled && data.chatFilterEnabled
                && data.isFeatureEnabled("phrase-alerts")) {
            ChatFilterEngine engine = new ChatFilterEngine();
            for (String word : data.blockedWords) {
                if (word != null && !word.isBlank() && word.length() <= 48) engine.addBlockedWord(word);
            }
            ChatFilterEngine.Category category = engine.classify(message);
            if (category != ChatFilterEngine.Category.NORMAL) {
                addAlert(data, "CHAT " + category + ": " + compact(message));
                changed = true;
            }
        }
        if (changed) data.save();
    }

    public static void onOutgoingCommand(String command) {
        if (command == null || command.isBlank()) return;
        FeatureDataStore data = FeatureDataStore.get();
        if (!data.chatSafetyEnabled || !data.isFeatureEnabled("tpa-payment-warnings")) return;
        String normalized = command.startsWith("/") ? command : "/" + command;
        ChatSafetyGuard.Risk risk = ChatSafetyGuard.inspectCommand(normalized);
        if (risk != ChatSafetyGuard.Risk.NONE) {
            addAlert(data, "SAFETY: " + ChatSafetyGuard.explanation(risk)
                    + " Command: " + compact(normalized));
            data.save();
        }
    }

    private static void addAlert(FeatureDataStore data, String alert) {
        data.recentAlerts.add(0, alert);
        while (data.recentAlerts.size() > 50) {
            data.recentAlerts.remove(data.recentAlerts.size() - 1);
        }
    }

    private static String compact(String text) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 180 ? normalized : normalized.substring(0, 177) + "...";
    }
}
