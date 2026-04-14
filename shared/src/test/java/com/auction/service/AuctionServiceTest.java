package com.auction.service;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import com.auction.manager.AuctionManager;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class AuctionServiceTest {

    private AuctionServiceImpl auctionService;
    private AuctionManager manager;

    @BeforeEach
    void setUp() {
        auctionService = new AuctionServiceImpl(null);
        manager = AuctionManager.getInstance();
    }

    @Test
    void testPlaceBid_ThrowsAuctionClosedException() {
        // Giả lập một phiên đấu giá đã kết thúc
        Auction closedAuction = new Auction(1L, 100L, LocalDateTime.now().minusDays(2), LocalDateTime.now().minusDays(1), AuctionStatus.FINISHED);
        manager.addAuction(closedAuction);

        Bid newBid = new Bid(1L, 1L, 99L, 500.0, LocalDateTime.now());

        // Kiểm tra xem hệ thống có bắn ra đúng lỗi AuctionClosedException không
        assertThrows(AuctionClosedException.class, () -> {
            auctionService.placeBid(1L, 99L, 500.0);
        }, "Phải bắn lỗi khi phiên đấu giá không ở trạng thái RUNNING");
    }

    @Test
    void testPlaceBid_ThrowsInvalidBidException_WhenPriceTooLow() {
        // Giả lập một phiên đang chạy, giá hiện tại đang là 1000
        Auction runningAuction = new Auction(2L, 101L, LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);
        runningAuction.addBid(new Bid(10L, 2L, 88L, 1000.0, LocalDateTime.now()));
        manager.addAuction(runningAuction);

        // Đặt giá mới chỉ có 500 (Thấp hơn giá hiện tại)
        Bid lowBid = new Bid(2L, 2L, 99L, 500.0, LocalDateTime.now());

        // Kiểm tra xem hệ thống có chặn lại không
        assertThrows(InvalidBidException.class, () -> {
            auctionService.placeBid(2L, 99L, 500.0);
        }, "Phải bắn lỗi khi giá đặt thấp hơn giá cao nhất hiện tại");
    }
}