package dev.ecoplus.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AssistantServicePrivacyTest {
    @Test
    void remoteProviderWithoutContextSharingReceivesOnlyCurrentQuestion() {
        List<AIMessage> history = List.of(
                new AIMessage("user", "Check my inventory."),
                new AIMessage("assistant", "I saw 64 emeralds and your coordinates."),
                new AIMessage("user", "What is my balance?")
        );

        List<AIMessage> request = AssistantService.buildProviderMessages(
                "What is my balance?",
                history,
                false,
                "\nPRIVATE_GAME_CONTEXT"
        );

        assertEquals(2, request.size());
        assertEquals("system", request.get(0).role());
        assertEquals("user", request.get(1).role());
        assertTrue(request.get(1).content().startsWith("What is my balance?"));
        assertTrue(request.get(1).content().contains("Previous conversation history is withheld"));
        assertFalse(request.get(1).content().contains("64 emeralds"));
        assertFalse(request.get(1).content().contains("coordinates"));
        assertFalse(request.get(1).content().contains("PRIVATE_GAME_CONTEXT"));
    }

    @Test
    void contextOptInIncludesRecentConversationAndSelectedContext() {
        List<AIMessage> history = List.of(
                new AIMessage("user", "Check my inventory."),
                new AIMessage("assistant", "You have 64 emeralds."),
                new AIMessage("user", "How much are the emeralds worth?")
        );

        List<AIMessage> request = AssistantService.buildProviderMessages(
                "How much are the emeralds worth?",
                history,
                true,
                "\nGAME_CONTEXT_AND_MARKET_EVIDENCE"
        );

        assertEquals(4, request.size());
        assertEquals("You have 64 emeralds.", request.get(2).content());
        assertTrue(request.get(3).content().contains("GAME_CONTEXT_AND_MARKET_EVIDENCE"));
    }

    @Test
    void nullConversationStillSendsCurrentQuestion() {
        List<AIMessage> request = AssistantService.buildProviderMessages(
                "Hello ECO+",
                null,
                false,
                "ignored context"
        );

        assertEquals(2, request.size());
        assertTrue(request.get(1).content().startsWith("Hello ECO+"));
        assertFalse(request.get(1).content().contains("ignored context"));
    }
}
