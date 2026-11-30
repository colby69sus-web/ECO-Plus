package dev.ecoplus.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AssistantConfigPrivacyTest {
    @Test
    void loopbackOllamaIsTreatedAsLocal() {
        AssistantConfig config = new AssistantConfig();
        config.provider = "ollama";
        config.endpoint = "http://localhost:11434";

        assertTrue(config.usesLocalProvider());

        config.endpoint = "http://127.0.0.1:11434";
        assertTrue(config.usesLocalProvider());

        config.endpoint = "http://[::1]:11434";
        assertTrue(config.usesLocalProvider());
    }

    @Test
    void remoteOllamaRequiresContextSharingOptIn() {
        AssistantConfig config = new AssistantConfig();
        config.provider = "ollama";
        config.endpoint = "http://192.168.1.50:11434";

        assertFalse(config.usesLocalProvider());
    }

    @Test
    void onlineProviderIsNeverAutomaticallyTreatedAsLocal() {
        AssistantConfig config = new AssistantConfig();
        config.provider = "openai-compatible";
        config.endpoint = "http://localhost:8080/v1";

        assertFalse(config.usesLocalProvider());
    }

    @Test
    void invalidEndpointIsNotTreatedAsLocal() {
        AssistantConfig config = new AssistantConfig();
        config.provider = "ollama";
        config.endpoint = "not a URI";

        assertFalse(config.usesLocalProvider());
    }
}
