package dev.ecoplus.chat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChatSafetyTest {
    @Test void classifiesAdvertisementAndCustomTerms() {
        ChatFilterEngine filter = new ChatFilterEngine();
        assertEquals(ChatFilterEngine.Category.ADVERTISEMENT, filter.classify("join my server"));
        filter.addBlockedWord("fake shop");
        assertEquals(ChatFilterEngine.Category.CUSTOM_WORD, filter.classify("this is a fake shop"));
    }
    @Test void warnsOnPaymentAndTeleportCommandsWithoutExecutingThem() {
        assertEquals(ChatSafetyGuard.Risk.PAYMENT, ChatSafetyGuard.inspectCommand("/pay player 1000"));
        assertEquals(ChatSafetyGuard.Risk.TELEPORT, ChatSafetyGuard.inspectCommand("/tpa player"));
        assertEquals(ChatSafetyGuard.Risk.NONE, ChatSafetyGuard.inspectCommand("/spawn"));
    }
}
