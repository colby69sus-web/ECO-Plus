package dev.ecoplus.integration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DonutMarketQueryTest {
    @Test
    void extractsSimpleItemPriceQuestion() {
        var query = DonutMarketQuery.parse("How much are pickles?").orElseThrow();
        assertEquals("pickles", query.itemSearch());
        assertEquals("lowest_price", query.sort());
    }

    @Test
    void extractsCheapestItemAndRemovesAuctionHouseSuffix() {
        var query = DonutMarketQuery.parse("Find me the cheapest diamond block on AH").orElseThrow();
        assertEquals("diamond block", query.itemSearch());
        assertEquals("lowest_price", query.sort());
    }

    @Test
    void selectsHighestPriceForMostExpensiveQuestion() {
        var query = DonutMarketQuery.parse("What's the most expensive item on AH?").orElseThrow();
        assertEquals("", query.itemSearch());
        assertEquals("highest_price", query.sort());
    }

    @Test
    void extractsBulkItemQuestionWithSellForEnding() {
        var query = DonutMarketQuery.parse("How much would 5 stacks of emeralds sell for?").orElseThrow();
        assertEquals("emeralds", query.itemSearch());
    }

    @Test
    void doesNotTreatGenericCheapestItemAsAnItemName() {
        var query = DonutMarketQuery.parse("What's the cheapest item on AH?").orElseThrow();
        assertEquals("", query.itemSearch());
        assertEquals("lowest_price", query.sort());
    }
}
