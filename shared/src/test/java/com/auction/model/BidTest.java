package com.auction.model;

import com.auction.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BidTest {

    @Test
    void constructorsAndGettersWork() {
        LocalDateTime now = LocalDateTime.now();
        Bid bid = new Bid(1L, 2L, 3L, 99.5, now);

        assertEquals(1L, bid.getId());
        assertEquals(2L, bid.getAuctionId());
        assertEquals(3L, bid.getBidderId());
        assertEquals(99.5, bid.getAmount());
        assertEquals(now, bid.getTime());
    }

    @Test
    void noArgConstructorAndSetIdWork() {
        Bid bid = new Bid();
        bid.setId(10L);
        assertEquals(10L, bid.getId());
    }

    @Test
    void copyConstructorWorksAndRejectsNull() {
        Bid original = new Bid(7L, 8L, 9L, 123.0, LocalDateTime.now());
        Bid copy = new Bid(original);

        assertEquals(original.getId(), copy.getId());
        assertEquals(original.getAmount(), copy.getAmount());

        ValidationException ex = assertThrows(ValidationException.class, () -> new Bid(null));
        assertTrue(ex.getMessage().contains("Bid null"));
    }

    @Test
    void equalsAndHashCodeBasedOnId() {
        Bid first = new Bid(1L, 2L, 3L, 50.0, LocalDateTime.now());
        Bid second = new Bid(1L, 9L, 8L, 60.0, LocalDateTime.now());
        Bid third = new Bid(2L, 2L, 3L, 50.0, LocalDateTime.now());

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, third);
        assertNotEquals(first, "not-bid");
    }
}
