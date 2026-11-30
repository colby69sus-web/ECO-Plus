package dev.ecoplus.ai;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AIProvider {
    CompletableFuture<String> complete(List<AIMessage> messages);
    String displayName();
}
