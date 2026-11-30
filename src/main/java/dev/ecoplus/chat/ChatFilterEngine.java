package dev.ecoplus.chat;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side chat classification. It does not delete or suppress server messages. */
public final class ChatFilterEngine {
    public enum Category { ADVERTISEMENT, CUSTOM_WORD, NORMAL }

    private final Set<String> blockedWords = ConcurrentHashMap.newKeySet();

    public void addBlockedWord(String word) {
        String normalized = normalize(word);
        if (normalized.isEmpty()) throw new IllegalArgumentException("Word cannot be empty.");
        if (normalized.length() > 48) throw new IllegalArgumentException("Word is too long.");
        blockedWords.add(normalized);
    }

    public void removeBlockedWord(String word) {
        blockedWords.remove(normalize(word));
    }

    public Set<String> blockedWords() {
        return Set.copyOf(blockedWords);
    }

    public Category classify(String message) {
        String normalized = normalize(message);
        if (normalized.isEmpty()) return Category.NORMAL;
        if (blockedWords.stream().anyMatch(normalized::contains)) return Category.CUSTOM_WORD;
        if (containsAny(normalized, "free rank", "join my server", "click my link",
                "discord.gg/", "www.", "http://", "https://")) {
            return Category.ADVERTISEMENT;
        }
        return Category.NORMAL;
    }

    public boolean matchesAny(String message, Collection<String> terms) {
        String normalized = normalize(message);
        return terms != null && terms.stream().map(ChatFilterEngine::normalize)
                .filter(term -> !term.isEmpty()).anyMatch(normalized::contains);
    }

    private static boolean containsAny(String text, String... terms) {
        for (String term : terms) if (text.contains(term)) return true;
        return false;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }
}
