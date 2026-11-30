package dev.ecoplus.integration;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class DonutSmpApiClientTest {
    @Test
    void parsesDocumentedAuctionListingFields() {
        String json = """
                {
                  "status": 200,
                  "result": [
                    {
                      "item": {
                        "id": "minecraft:emerald",
                        "count": 64,
                        "display_name": "Emerald",
                        "lore": ["Market listing"]
                      },
                      "price": 320.0,
                      "seller": {"name": "ExampleSeller", "uuid": "00000000-0000-0000-0000-000000000000"},
                      "time_left": 3600
                    }
                  ]
                }
                """;

        var listings = DonutSmpApiClient.parseListings(json);

        assertEquals(1, listings.size());
        assertEquals("minecraft:emerald", listings.get(0).itemId());
        assertEquals(64, listings.get(0).count());
        assertEquals(new BigDecimal("320.0"), listings.get(0).totalPrice());
        assertEquals(new BigDecimal("5"), listings.get(0).unitPrice());
        assertEquals("ExampleSeller", listings.get(0).seller());
        assertEquals("Market listing", listings.get(0).lore().get(0));
    }

    @Test
    void rejectsMalformedResponseWithoutResultArray() {
        assertThrows(
                IllegalArgumentException.class,
                () -> DonutSmpApiClient.parseListings("{\"status\":200}")
        );
    }
}
