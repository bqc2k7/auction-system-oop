package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class AuctionTest {

    private Auction auction;

    @BeforeEach
    public void setup() {
        // Khởi tạo một phiên đấu giá đang MỞ (OPEN) với 1 mức giá ban đầu là 10.0
        auction = new Auction(1L, 100L, LocalDateTime.now().minusMinutes(5),
                LocalDateTime.now().plusDays(2), AuctionStatus.OPEN);

        // FIX: getBids() trả về defensive copy nên gọi .add() trên đó vô tác dụng.
        // Chỉ cần dùng auction.addBid() để thêm bid vào danh sách nội bộ thật sự.
        Bid initialBid = new Bid(1L, 1L, 1L, 10.0, LocalDateTime.now());
        auction.addBid(initialBid);
    }

    // --- Test 1: Đặt giá hợp lệ ---
    @Test
    public void testValidBid() {
        // Giá 15.0 > giá hiện tại 10.0 → hợp lệ
        Bid newBid = new Bid(2L, 1L, 2L, 15.0, LocalDateTime.now());
        auction.addBid(newBid);

        // Sau setup đã có 1 bid (10.0), thêm 1 bid nữa (15.0) → tổng 2
        assertEquals(2, auction.getBids().size());
    }

    // --- Test 2: Đặt giá thấp hơn → InvalidBidException ---
    @Test
    public void testInvalidBid_ThrowsInvalidBidException() {
        // Đặt giá 5.0 < giá cao nhất hiện tại (10.0) → phải bị từ chối
        Bid lowBid = new Bid(2L, 1L, 2L, 5.0, LocalDateTime.now());

        assertThrows(InvalidBidException.class, () -> auction.addBid(lowBid),
                "Phải ném InvalidBidException khi giá đặt thấp hơn giá cao nhất");
    }

    // --- Test 3: Đặt giá bằng mức cao nhất → InvalidBidException ---
    @Test
    public void testInvalidBid_SameAmount_ThrowsInvalidBidException() {
        // Đặt giá bằng đúng 10.0 (không hơn) → cũng phải bị từ chối
        Bid sameBid = new Bid(2L, 1L, 2L, 10.0, LocalDateTime.now());

        assertThrows(InvalidBidException.class, () -> auction.addBid(sameBid),
                "Phải ném InvalidBidException khi giá đặt bằng giá cao nhất hiện tại");
    }

    // --- Test 4: Đặt giá vào phiên đã đóng → AuctionClosedException ---
    @Test
    public void testAuctionClosed_ThrowsAuctionClosedException() {
        // Đóng phiên đấu giá
        auction.setStatus(AuctionStatus.FINISHED);

        Bid newBid = new Bid(2L, 1L, 2L, 20.0, LocalDateTime.now());

        assertThrows(AuctionClosedException.class, () -> auction.addBid(newBid),
                "Phải ném AuctionClosedException khi phiên đã kết thúc");
    }
}
