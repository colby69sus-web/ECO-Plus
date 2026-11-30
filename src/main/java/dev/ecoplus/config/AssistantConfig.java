package dev.ecoplus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Local ECO+ settings. API keys are deliberately read from environment
 * variables and are never written to the config file.
 */
public final class AssistantConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("ecoplus.json");

    public String provider = "ollama";
    public String endpoint = "http://localhost:11434";
    public String model = "qwen2.5:1.5b";
    public String apiKeyEnvironmentVariable = "OPENAI_API_KEY";
    public String donutApiKeyEnvironmentVariable = "DONUTSMP_API_KEY";
    public String serverProfile = "auto";
    public boolean allowOnlineGameContext = false;
    public int requestTimeoutSeconds = 90;

    public static synchronized AssistantConfig load() {
        if (!Files.exists(CONFIG_PATH)) {
            AssistantConfig config = new AssistantConfig();
            config.save();
            return config;
        }

        try {
            AssistantConfig loaded = GSON.fromJson(
                    Files.readString(CONFIG_PATH),
                    AssistantConfig.class
            );
            return loaded == null ? new AssistantConfig() : loaded.sanitized();
        } catch (Exception exception) {
            return new AssistantConfig();
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(sanitized()));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save ECO+ settings.", exception);
        }
    }

    public String apiKeyFromEnvironment() {
        String variable = apiKeyEnvironmentVariable == null
                ? "OPENAI_API_KEY"
                : apiKeyEnvironmentVariable.trim();
        if (variable.isEmpty()) {
            variable = "OPENAI_API_KEY";
        }
        String value = System.getenv(variable);
        return value == null ? "" : value.trim();
    }

    public boolean usesLocalProvider() {
        return provider == null || provider.equalsIgnoreCase("ollama");
    }

    private AssistantConfig sanitized() {
        if (provider == null || provider.isBlank()) provider = "ollama";
        if (endpoint == null || endpoint.isBlank()) endpoint = "http://localhost:11434";
        if (model == null || model.isBlank()) model = "qwen2.5:1.5b";
        if (apiKeyEnvironmentVariable == null || apiKeyEnvironmentVariable.isBlank()) {
            apiKeyEnvironmentVariable = "OPENAI_API_KEY";
        }
        if (donutApiKeyEnvironmentVariable == null || donutApiKeyEnvironmentVariable.isBlank()) {
            donutApiKeyEnvironmentVariable = "DONUTSMP_API_KEY";
        }
        if (serverProfile == null || serverProfile.isBlank()) serverProfile = "auto";
        requestTimeoutSeconds = Math.max(10, Math.min(180, requestTimeoutSeconds));
        return this;
    }
}
