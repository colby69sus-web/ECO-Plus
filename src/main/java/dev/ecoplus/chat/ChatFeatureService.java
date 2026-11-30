package dev.ecoplus.chat;

import dev.ecoplus.features.FeatureDataStore;

import java.util.List;
import java.util.regex.Pattern;

/** Observes client-visible chat and outgoing command text without suppressing or executing anything. */
public final class ChatFeatureService {
    private static final long SAVE_INTERVAL_MILLIS = 2_000L;
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static ChatFilterEngine cachedFilterEngine = new ChatFilterEngine();
    private static int cachedBlockedWordsHash = Integer.MIN_VALUE;
    private static int cachedBlockedWordsSize = -1;
    private static boolean pendingSave;
    private static long lastPersistEpochMillis = System.currentTimeMillis();

    private ChatFeatureService() { }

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
            pendingSave = true;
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
            ChatFilterEngine engine = filterEngineFor(data.blockedWords);
            ChatFilterEngine.Category category = engine.classify(message);
            if (category != ChatFilterEngine.Category.NORMAL) {
                addAlert(data, "CHAT " + category + ": " + compact(message));
                changed = true;
            }
        }
        // Serializing the full local feature store for every chat line can cause
        // disk and garbage-collection spikes on busy servers. Batch persistence.
        if (changed) pendingSave = true;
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
            pendingSave = true;
        }
    }

    /** Called from the client tick; disk writes are capped at one every two seconds. */
    public static void tick(long nowEpochMillis) {
        if (!pendingSave) return;
        long elapsed = nowEpochMillis - lastPersistEpochMillis;
        if (elapsed >= 0 && elapsed < SAVE_INTERVAL_MILLIS) return;
        flushPendingSave(nowEpochMillis);
    }

    /** Flush on disconnect so recent local alerts/history are not lost. */
    public static void flushPendingSave() {
        flushPendingSave(System.currentTimeMillis());
    }

    private static void flushPendingSave(long nowEpochMillis) {
        if (!pendingSave) return;
        try {
            FeatureDataStore.get().save();
            pendingSave = false;
            lastPersistEpochMillis = nowEpochMillis;
        } catch (RuntimeException ignored) {
            // Keep the dirty flag set so a later tick can retry the write.
        }
    }

    private static ChatFilterEngine filterEngineFor(List<String> words) {
        List<String> safeWords = words == null ? List.of() : words;
        int size = safeWords.size();
        int hash = safeWords.hashCode();
        if (size != cachedBlockedWordsSize || hash != cachedBlockedWordsHash) {
            ChatFilterEngine replacement = new ChatFilterEngine();
            for (String word : safeWords) {
                if (word != null && !word.isBlank() && word.length() <= 48) {
                    replacement.addBlockedWord(word);
                }
            }
            cachedFilterEngine = replacement;
            cachedBlockedWordsSize = size;
            cachedBlockedWordsHash = hash;
        }
        return cachedFilterEngine;
    }

    private static void addAlert(FeatureDataStore data, String alert) {
        data.recentAlerts.add(0, alert);
        while (data.recentAlerts.size() > 50) {
            data.recentAlerts.remove(data.recentAlerts.size() - 1);
        }
    }

    private static String compact(String text) {
        String normalized = WHITESPACE.matcher(text).replaceAll(" ").trim();
        return normalized.length() <= 180 ? normalized : normalized.substring(0, 177) + "...";
    }
}
