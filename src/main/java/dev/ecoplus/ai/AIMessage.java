package dev.ecoplus.ai;

/** A provider-neutral chat message. */
public record AIMessage(String role, String content) {
    public AIMessage {
        if (role == null || content == null) {
            throw new IllegalArgumentException("Message role and content are required.");
        }
    }
}
