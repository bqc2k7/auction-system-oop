package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AuctionTest {

    private Auction auction;

    @BeforeEach
    public void setup() {
        auction = new Auction(
                1L,
                100L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusDays(2),
                AuctionStatus.RUNNING
        );
        Bid initialBid = new Bid(1L, 1L, 1L, 10.0, LocalDateTime.now());
        auction.addBid(initialBid);
    }

    @Test
    public void testValidBid() {
        Bid newBid = new Bid(2L, 1L, 2L, 15.0, LocalDateTime.now());
        auction.addBid(newBid);
        assertEquals(2, auction.getBids().size());
    }

    @Test
    public void testInvalidBid_ThrowsInvalidBidException() {
        Bid newLowBid = new Bid(2L, 1L, 2L, 5.0, LocalDateTime.now());
        assertThrows(InvalidBidException.class, () -> auction.addBid(newLowBid));
    }

    @Test
    public void testInvalidBid_SameAmount_ThrowsInvalidBidException() {
        Bid newSameBid = new Bid(2L, 1L, 2L, 10.0, LocalDateTime.now());
        assertThrows(InvalidBidException.class, () -> auction.addBid(newSameBid));
    }

    @Test
    public void testAuctionClosed_ThrowsAuctionClosedException() {
        auction.setStatus(AuctionStatus.FINISHED);
        Bid newBid = new Bid(2L, 1L, 2L, 20.0, LocalDateTime.now());
        assertThrows(AuctionClosedException.class, () -> auction.addBid(newBid));
    }
}
