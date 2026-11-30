package dev.ecoplus.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Local-only assistant conversation persistence.
 * API keys and live game context snapshots are never stored here.
 */
public final class AssistantHistoryStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Entry>>() { }.getType();
    private static final Path HISTORY_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("ecoplus-history.json");

    private AssistantHistoryStore() {
    }

    public static synchronized List<Entry> load() {
        if (!Files.exists(HISTORY_PATH)) {
            return List.of();
        }

        try {
            List<Entry> entries = GSON.fromJson(Files.readString(HISTORY_PATH), LIST_TYPE);
            if (entries == null) {
                return List.of();
            }

            List<Entry> valid = entries.stream()
                    .filter(entry -> entry != null && entry.sender != null && entry.text != null)
                    .toList();
            return valid.size() <= 60 ? valid : valid.subList(valid.size() - 60, valid.size());
        } catch (Exception exception) {
            return List.of();
        }
    }

    public static synchronized void save(List<Entry> entries) {
        try {
            Files.createDirectories(HISTORY_PATH.getParent());
            List<Entry> valid = entries == null
                    ? List.of()
                    : entries.stream().filter(entry -> entry != null).toList();
            List<Entry> recent = valid.size() <= 60
                    ? valid
                    : valid.subList(valid.size() - 60, valid.size());
            Files.writeString(HISTORY_PATH, GSON.toJson(recent, LIST_TYPE));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save ECO+ conversation history.", exception);
        }
    }

    public static synchronized void clear() {
        try {
            Files.deleteIfExists(HISTORY_PATH);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not clear ECO+ conversation history.", exception);
        }
    }

    public static final class Entry {
        public String sender;
        public String text;
        public boolean user;
        public boolean assistant;

        public Entry() {
        }

        public Entry(String sender, String text, boolean user, boolean assistant) {
            this.sender = sender;
            this.text = text;
            this.user = user;
            this.assistant = assistant;
        }
    }
}
