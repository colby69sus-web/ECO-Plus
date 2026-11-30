package dev.ecoplus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Local ECO+ settings. API keys are deliberately read from environment
 * variables and are never written to the config file.
 */
public final class AssistantConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    // Resolve Fabric's config directory lazily. This keeps provider/config
    // logic independently testable without bootstrapping Minecraft or Fabric.

    public String provider = "ollama";
    public String endpoint = "http://localhost:11434";
    public String model = "qwen2.5:1.5b";
    public String apiKeyEnvironmentVariable = "OPENAI_API_KEY";
    public String donutApiKeyEnvironmentVariable = "DONUTSMP_API_KEY";
    public String serverProfile = "auto";
    public boolean allowOnlineGameContext = false;
    public int requestTimeoutSeconds = 90;

    public static synchronized AssistantConfig load() {
        Path configPath = configPath();
        if (!Files.exists(configPath)) {
            AssistantConfig config = new AssistantConfig();
            config.save();
            return config;
        }

        try {
            AssistantConfig loaded = GSON.fromJson(
                    Files.readString(configPath),
                    AssistantConfig.class
            );
            return loaded == null ? new AssistantConfig() : loaded.sanitized();
        } catch (Exception exception) {
            return new AssistantConfig();
        }
    }

    public synchronized void save() {
        Path configPath = configPath();
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, GSON.toJson(sanitized()));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save ECO+ settings.", exception);
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("ecoplus.json");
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

    /**
     * Only an Ollama endpoint bound to this same machine is treated as local.
     * Remote Ollama hosts require explicit game-context sharing opt-in.
     */
    public boolean usesLocalProvider() {
        if (provider == null || !provider.equalsIgnoreCase("ollama")
                || endpoint == null || endpoint.isBlank()) {
            return false;
        }

        try {
            String host = URI.create(endpoint.trim()).getHost();
            if (host == null) {
                return false;
            }
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            if (normalizedHost.startsWith("[") && normalizedHost.endsWith("]")) {
                normalizedHost = normalizedHost.substring(1, normalizedHost.length() - 1);
            }

            return normalizedHost.equals("localhost")
                    || normalizedHost.equals("127.0.0.1")
                    || normalizedHost.equals("::1")
                    || normalizedHost.equals("0:0:0:0:0:0:0:1");
        } catch (IllegalArgumentException exception) {
            return false;
        }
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
