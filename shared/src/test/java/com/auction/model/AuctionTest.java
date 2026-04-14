package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class AuctionTest {

    private Auction auction;

    @BeforeEach
    public void setup() {
        // Khởi tạo auction OPEN có 1 mức giá hiện tại là 10.0
        auction = new Auction(1L, 100L, LocalDateTime.now(), LocalDateTime.now().plusDays(2), AuctionStatus.OPEN);
        Bid initialBid = new Bid(1L, 1L, 1L, 10.0, LocalDateTime.now());
        auction.getBids().add(initialBid); // Directly adding to new list doesn't work since getBids returns a copy
        // wait, we must use addBid for the first bid, which should be valid
        auction.addBid(initialBid);
    }

    @Test
    public void testValidBid() {
        Bid newBid = new Bid(2L, 1L, 2L, 15.0, LocalDateTime.now());
        auction.addBid(newBid);

        // Đảm bảo số lượng bid là 2 thay vì 1
        assertEquals(2, auction.getBids().size());
    }

    @Test
    public void testInvalidBid_ThrowsInvalidBidException() {
        // Đặt một giá thấp hơn mức giá cao nhất (10.0)
        Bid newLowBid = new Bid(2L, 1L, 2L, 5.0, LocalDateTime.now());

        assertThrows(InvalidBidException.class, () -> {
            auction.addBid(newLowBid);
        });
    }

    @Test
    public void testInvalidBid_SameAmount_ThrowsInvalidBidException() {
        // Đặt một bằng mức giá cao nhất (10.0)
        Bid newSameBid = new Bid(2L, 1L, 2L, 10.0, LocalDateTime.now());

        assertThrows(InvalidBidException.class, () -> {
            auction.addBid(newSameBid);
        });
    }

    @Test
    public void testAuctionClosed_ThrowsAuctionClosedException() {
        // Cập nhật trạng thái Auction thành FINISHED
        auction.setStatus(AuctionStatus.FINISHED);

        Bid newBid = new Bid(2L, 1L, 2L, 20.0, LocalDateTime.now());

        assertThrows(AuctionClosedException.class, () -> {
            auction.addBid(newBid);
        });
    }
}
