package dev.ecoplus.integration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DonutSmpAccountApiTest {
    @Test
    void parsesPlayerBalanceAndRelatedStats() {
        String json = """
                {
                  "status": 200,
                  "result": {
                    "money": 123456.75,
                    "shards": 42,
                    "money_made_from_sell": 70000,
                    "money_spent_on_shop": 25000
                  }
                }
                """;

        String evidence = DonutSmpApiClient.parsePlayerStats("ExamplePlayer", json);

        assertTrue(evidence.contains("Player: ExamplePlayer"));
        assertTrue(evidence.contains("Current balance: $123456.75"));
        assertTrue(evidence.contains("Shards: 42"));
        assertTrue(evidence.contains("Money made from sell: $70000"));
        assertTrue(evidence.contains("Money spent on shop: $25000"));
    }

    @Test
    void parsesMoneyLeaderboardEntries() {
        String json = """
                {
                  "status": 200,
                  "result": [
                    {"username": "RichPlayer", "uuid": "uuid-1", "value": 900000},
                    {"username": "SecondPlayer", "uuid": "uuid-2", "value": 800000}
                  ]
                }
                """;

        String evidence = DonutSmpApiClient.parseMoneyLeaderboard(json, 1);

        assertTrue(evidence.contains("1. RichPlayer — $900000"));
        assertTrue(evidence.contains("2. SecondPlayer — $800000"));
        assertTrue(evidence.contains("official DonutSMP money leaderboard API"));
    }

    @Test
    void rejectsNonSuccessApiStatus() {
        String json = """
                {
                  "status": 401,
                  "result": {}
                }
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> DonutSmpApiClient.parsePlayerStats("ExamplePlayer", json)
        );
    }
}
