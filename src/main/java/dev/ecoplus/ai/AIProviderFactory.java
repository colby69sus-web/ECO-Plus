package dev.ecoplus.ai;

import dev.ecoplus.config.AssistantConfig;

public final class AIProviderFactory {
    private AIProviderFactory() {
    }

    public static AIProvider create(AssistantConfig config) {
        if (config.provider.equalsIgnoreCase("ollama")) {
            return new OllamaProvider(config);
        }
        if (config.provider.equalsIgnoreCase("openai")
                || config.provider.equalsIgnoreCase("openai-compatible")) {
            return new OpenAICompatibleProvider(config);
        }
        throw new IllegalArgumentException(
                "Unknown ECO+ AI provider '" + config.provider
                        + "'. Use 'ollama' or 'openai-compatible'."
        );
    }
}
