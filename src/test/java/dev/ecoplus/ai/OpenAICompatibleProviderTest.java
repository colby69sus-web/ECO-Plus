package dev.ecoplus.ai;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;

class OpenAICompatibleProviderTest {
    @Test
    void appendsChatCompletionsPathToHttpsBaseEndpoint() {
        URI uri = OpenAICompatibleProvider.chatCompletionsUri("https://api.openai.com/v1/");
        assertEquals("https://api.openai.com/v1/chat/completions", uri.toString());
    }

    @Test
    void keepsExistingChatCompletionsPath() {
        URI uri = OpenAICompatibleProvider.chatCompletionsUri(
                "https://example.com/v1/chat/completions"
        );
        assertEquals("https://example.com/v1/chat/completions", uri.toString());
    }

    @Test
    void allowsLocalLoopbackHttpEndpoints() {
        assertEquals(
                "http://localhost:8080/v1/chat/completions",
                OpenAICompatibleProvider.chatCompletionsUri("http://localhost:8080/v1").toString()
        );
        assertEquals(
                "http://127.0.0.1:8080/v1/chat/completions",
                OpenAICompatibleProvider.chatCompletionsUri("http://127.0.0.1:8080/v1").toString()
        );
        assertEquals(
                "http://[::1]:8080/v1/chat/completions",
                OpenAICompatibleProvider.chatCompletionsUri("http://[::1]:8080/v1").toString()
        );
    }

    @Test
    void rejectsRemoteHttpBecauseAuthorizationContainsAnApiKey() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> OpenAICompatibleProvider.chatCompletionsUri("http://192.168.1.20:8080/v1")
        );
        assertTrue(exception.getMessage().contains("HTTPS"));
    }

    @Test
    void rejectsNonHttpSchemesEvenOnLoopback() {
        assertThrows(
                IllegalArgumentException.class,
                () -> OpenAICompatibleProvider.chatCompletionsUri("ftp://localhost/v1")
        );
    }

    @Test
    void rejectsEmbeddedUrlCredentials() {
        assertThrows(
                IllegalArgumentException.class,
                () -> OpenAICompatibleProvider.chatCompletionsUri("https://user:pass@example.com/v1")
        );
    }
}
