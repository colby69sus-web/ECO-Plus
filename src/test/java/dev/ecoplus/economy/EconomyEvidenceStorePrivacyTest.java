package dev.ecoplus.economy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EconomyEvidenceStorePrivacyTest {
    @AfterEach
    void clearCapturedState() {
        EconomyEvidenceStore.clear();
    }

    @Test
    void unrelatedChatIsNotCapturedAsEconomyEvidence() {
        EconomyEvidenceStore.clear();
        EconomyEvidenceStore.recordServerMessage("Hello everyone", "visible chat");

        assertTrue(EconomyEvidenceStore.recentObservations().isEmpty());
        assertTrue(EconomyEvidenceStore.promptContext()
                .contains("No economy command output or recent server messages"));
    }

    @Test
    void onlyMessagesInsideAnEconomyCommandWindowBecomeEvidence() {
        EconomyEvidenceStore.clear();
        EconomyEvidenceStore.recordCommand("/bal");
        EconomyEvidenceStore.recordServerMessage("Balance: $1250", "visible chat");

        assertEquals(2, EconomyEvidenceStore.recentObservations().size());
        assertTrue(EconomyEvidenceStore.promptContext().contains("Balance: $1250"));
    }
}
