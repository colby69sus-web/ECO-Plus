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

public final class OpenAICompatibleProvider implements AIProvider {
    private final AssistantConfig config;
    private final HttpClient httpClient;

    public OpenAICompatibleProvider(AssistantConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    @Override
    public CompletableFuture<String> complete(List<AIMessage> messages) {
        String apiKey = config.apiKeyFromEnvironment();
        if (apiKey.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "No API key found. Set the environment variable named "
                            + config.apiKeyEnvironmentVariable + " and restart Minecraft."
            ));
        }

        JsonObject body = new JsonObject();
        body.addProperty("model", config.model);
        JsonArray messageArray = new JsonArray();
        for (AIMessage message : messages) {
            JsonObject entry = new JsonObject();
            entry.addProperty("role", message.role());
            entry.addProperty("content", message.content());
            messageArray.add(entry);
        }
        body.add("messages", messageArray);

        URI uri = chatCompletionsUri(config.endpoint);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(config.requestTimeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        throw new CompletionException(new IllegalStateException(
                                "AI provider returned HTTP " + response.statusCode()
                                        + ". Check the endpoint, model and API account."
                        ));
                    }
                    try {
                        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                        String text = json.getAsJsonArray("choices")
                                .get(0).getAsJsonObject()
                                .getAsJsonObject("message")
                                .get("content").getAsString();
                        if (text.isBlank()) {
                            throw new IllegalStateException("The AI provider returned an empty response.");
                        }
                        return text;
                    } catch (RuntimeException exception) {
                        throw new CompletionException(new IllegalStateException(
                                "The AI provider response was not in Chat Completions format.",
                                exception
                        ));
                    }
                });
    }

    @Override
    public String displayName() {
        return "OpenAI-compatible / " + config.model;
    }

    static URI chatCompletionsUri(String endpoint) {
        String normalized = endpoint == null ? "" : endpoint.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("The AI endpoint is empty.");
        }

        URI uri = URI.create(
                normalized.endsWith("/chat/completions")
                        ? normalized
                        : normalized + "/chat/completions"
        );
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException(
                    "The AI endpoint must be a valid HTTP(S) URL without embedded credentials."
            );
        }

        String normalizedHost = host.toLowerCase(java.util.Locale.ROOT);
        if (normalizedHost.startsWith("[") && normalizedHost.endsWith("]")) {
            normalizedHost = normalizedHost.substring(1, normalizedHost.length() - 1);
        }
        boolean loopback = normalizedHost.equals("localhost")
                || normalizedHost.equals("127.0.0.1")
                || normalizedHost.equals("::1")
                || normalizedHost.equals("0:0:0:0:0:0:0:1");

        boolean secureRemote = scheme.equalsIgnoreCase("https");
        boolean localHttp = loopback && scheme.equalsIgnoreCase("http");
        if (!secureRemote && !localHttp) {
            throw new IllegalArgumentException(
                    "Remote AI endpoints must use HTTPS because ECO+ sends an API key in the Authorization header. "
                            + "HTTP is allowed only for localhost/loopback endpoints."
            );
        }

        return uri;
    }
}
