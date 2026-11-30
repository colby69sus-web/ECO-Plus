package dev.ecoplus.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ecoplus.config.AssistantConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class OllamaProvider implements AIProvider {
    private final AssistantConfig config;
    private final HttpClient httpClient;

    public OllamaProvider(AssistantConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    @Override
    public CompletableFuture<String> complete(List<AIMessage> messages) {
        JsonObject body = new JsonObject();
        body.addProperty("model", config.model);
        body.addProperty("stream", false);

        JsonArray messageArray = new JsonArray();
        for (AIMessage message : messages) {
            JsonObject entry = new JsonObject();
            entry.addProperty("role", message.role());
            entry.addProperty("content", message.content());
            messageArray.add(entry);
        }
        body.add("messages", messageArray);

        URI uri = endpointUri(config.endpoint, "/api/chat");
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(config.requestTimeoutSeconds))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        throw new CompletionException(new IllegalStateException(
                                "Ollama returned HTTP " + response.statusCode()
                        ));
                    }
                    try {
                        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                        String text = json.getAsJsonObject("message").get("content").getAsString();
                        if (text.isBlank()) {
                            throw new IllegalStateException("Ollama returned an empty response.");
                        }
                        return text;
                    } catch (RuntimeException exception) {
                        throw new CompletionException(new IllegalStateException(
                                "Could not read Ollama's response. Check that the selected model supports chat.",
                                exception
                        ));
                    }
                });
    }

    @Override
    public String displayName() {
        return "Ollama / " + config.model;
    }

    static URI endpointUri(String endpoint, String path) {
        String normalized = endpoint == null ? "" : endpoint.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("The AI endpoint is empty.");
        }
        return URI.create(normalized + path);
    }
}
