package com.auction.model;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import com.auction.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuctionTest {

  public static final int MINUTES = 5;
  public static final double AMOUNT = 15.0;
  public static final double AMOUNT1 = 5.0;
  public static final double AMOUNT2 = 20.0;
  private Auction auction;

  @BeforeEach
  public void setup() {
    // Khởi tạo một phiên đấu giá đang MỞ (OPEN) với 1 mức giá ban đầu là 10.0
    auction = new Auction(1L, 100L, LocalDateTime.now().minusMinutes(MINUTES),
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
    Bid newBid = new Bid(2L, 1L, 2L, AMOUNT, LocalDateTime.now());
    auction.addBid(newBid);

    // Sau setup đã có 1 bid (10.0), thêm 1 bid nữa (15.0) → tổng 2
    assertEquals(2, auction.getBids().size());
  }

  // --- Test 2: Đặt giá thấp hơn → InvalidBidException ---
  @Test
  public void testInvalidBidThrowsInvalidBidException() {
    // Đặt giá 5.0 < giá cao nhất hiện tại (10.0) → phải bị từ chối
    Bid lowBid = new Bid(2L, 1L, 2L, AMOUNT1, LocalDateTime.now());

    assertThrows(InvalidBidException.class, () -> auction.addBid(lowBid),
        "Phải ném InvalidBidException khi giá đặt thấp hơn giá cao nhất");
  }

  // --- Test 3: Đặt giá bằng mức cao nhất → InvalidBidException ---
  @Test
  public void testInvalidBidSameAmountThrowsInvalidBidException() {
    // Đặt giá bằng đúng 10.0 (không hơn) → cũng phải bị từ chối
    Bid sameBid = new Bid(2L, 1L, 2L, 10.0, LocalDateTime.now());

    assertThrows(InvalidBidException.class, () -> auction.addBid(sameBid),
        "Phải ném InvalidBidException khi giá đặt bằng giá cao nhất hiện tại");
  }

  // --- Test 4: Đặt giá vào phiên đã đóng → AuctionClosedException ---
  @Test
  public void testAuctionClosedThrowsAuctionClosedException() {
    // Đóng phiên đấu giá
    auction.setStatus(AuctionStatus.FINISHED);

    Bid newBid = new Bid(2L, 1L, 2L, AMOUNT2, LocalDateTime.now());

    assertThrows(AuctionClosedException.class, () -> auction.addBid(newBid),
        "Phải ném AuctionClosedException khi phiên đã kết thúc");
  }

  @Test
  public void testCloseWhenNoBids() {
    // Tạo auction mới chưa có bid
    Auction emptyAuction = new Auction(2L, 101L, LocalDateTime.now(),
        LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    emptyAuction.close();

    assertEquals(AuctionStatus.CANCELED, emptyAuction.getStatus(),
        "Auction không có bid khi close phải chuyển sang trạng thái CANCELED");
  }

  @Test
  public void testFirstBidCanEqualStartingPrice() {
    Auction newAuction = new Auction(3L, 102L, 100.0,
        LocalDateTime.now().minusMinutes(1),
        LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    Bid openingBid = new Bid(3L, 3L, 2L, 100.0, LocalDateTime.now());
    newAuction.addBid(openingBid);

    assertEquals(1, newAuction.getBids().size());
  }

  @Test
  public void testFirstBidBelowStartingPriceThrowsException() {
    Auction newAuction = new Auction(3L, 102L, 100.0,
        LocalDateTime.now().minusMinutes(1),
        LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    Bid lowBid = new Bid(3L, 3L, 2L, 99.0, LocalDateTime.now());

    assertThrows(InvalidBidException.class, () -> newAuction.addBid(lowBid));
  }

  @Test
  public void testBidMustRespectMinStep() {
    Auction newAuction = new Auction(4L, 103L, 100.0, 20.0,
        LocalDateTime.now().minusMinutes(1),
        LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    Bid openingBid = new Bid(4L, 4L, 2L, 100.0, LocalDateTime.now());
    newAuction.addBid(openingBid);

    Bid lowBid = new Bid(5L, 4L, 3L, 119.0, LocalDateTime.now());
    InvalidBidException exception = assertThrows(InvalidBidException.class,
        () -> newAuction.addBid(lowBid));

    assertTrue(exception.getMessage().contains("120.0"));
  }

  @Test
  public void testSecondBidExactlyCurrentPlusMinStepPasses() {
    Auction newAuction = new Auction(4L, 103L, 100.0, 20.0,
        LocalDateTime.now().minusMinutes(1),
        LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    newAuction.addBid(new Bid(4L, 4L, 2L, 100.0, LocalDateTime.now()));
    newAuction.addBid(new Bid(5L, 4L, 3L, 120.0, LocalDateTime.now()));

    assertEquals(2, newAuction.getBids().size());
  }

  @Test
  public void testWinnerSetAfterClose() {
    // auction đã có 1 bid (bidderId = 1L) trong setup
    auction.close();

    assertEquals(AuctionStatus.FINISHED, auction.getStatus());
    // WinnerId phải là của người đặt giá cao nhất (1L)
    assertEquals(1L, (long) auction.getBids().get(0).getBidderId(),
        "WinnerId phải khớp với bidderId của highest bid");
  }

  @Test
  public void testMarkAsPaidWrongBidderThrowsException() {
    // auction đã có 1 bid của bidder 1L
    auction.close();

    // Thử thanh toán bởi bidder 99L (không phải winner)
    assertThrows(ValidationException.class, () -> auction.markAsPaid(99L),
        "Chỉ winner mới được phép thanh toán");
  }

  @Test
  public void testGetBidsReturnsDefensiveCopy() {
    int originalSize = auction.getBids().size();

    auction.getBids().clear();

    assertEquals(originalSize, auction.getBids().size());
  }

  @Test
  public void testCopyConstructorCreatesIndependentAuction() {
    Auction copy = new Auction(auction);

    copy.addBid(new Bid(2L, 1L, 2L, AMOUNT, LocalDateTime.now()));

    assertNotSame(auction, copy);
    assertEquals(1, auction.getBids().size());
    assertEquals(2, copy.getBids().size());
  }

  @Test
  public void testCopyConstructorRejectsNull() {
    ValidationException exception = assertThrows(ValidationException.class,
        () -> new Auction(null));

    assertTrue(exception.getMessage().contains("Auction null"));
  }

  @Test
  public void testExpiredAuctionClosesOnRefresh() {
    Auction expired = new Auction(5L, 104L, 50.0,
        LocalDateTime.now().minusHours(2),
        LocalDateTime.now().minusHours(1), AuctionStatus.RUNNING);

    expired.refreshStatus();

    assertEquals(AuctionStatus.CANCELED, expired.getStatus());
    assertNull(expired.getWinnerId());
  }

  @Test
  public void testFutureAuctionRefreshesToOpen() {
    Auction future = new Auction(6L, 105L, 50.0,
        LocalDateTime.now().plusHours(1),
        LocalDateTime.now().plusHours(2), AuctionStatus.RUNNING);

    future.refreshStatus();

    assertEquals(AuctionStatus.OPEN, future.getStatus());
  }

  @Test
  public void testMarkAsPaidByWinnerSetsPaid() {
    auction.close();

    auction.markAsPaid(1L);

    assertEquals(AuctionStatus.PAID, auction.getStatus());
    assertEquals(1L, auction.getWinnerId());
  }

  @Test
  public void testMarkAsPaidWithoutWinnerThrowsException() {
    Auction emptyAuction = new Auction(7L, 106L, LocalDateTime.now(),
        LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);

    assertThrows(IllegalStateException.class, () -> emptyAuction.markAsPaid(1L));
  }

  @Test
  public void testSettersAndEqualsHashCodeWork() {
    Auction first = new Auction(8L, 107L, LocalDateTime.now(),
        LocalDateTime.now().plusHours(1), AuctionStatus.OPEN);
    Auction second = new Auction(8L, 108L, LocalDateTime.now(),
        LocalDateTime.now().plusHours(2), AuctionStatus.OPEN);

    first.setStartTime(LocalDateTime.now().minusMinutes(1));
    first.setEndTime(LocalDateTime.now().plusMinutes(1));
    first.setMinStep(5.0);
    first.setStatus(AuctionStatus.RUNNING);

    assertEquals(AuctionStatus.RUNNING, first.getStatus());
    assertEquals(5.0, first.getMinStep());
    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
  }

  //Them test cho feature/prevent-self-outbid
  @Test
  public void testHighestBidderCannotBidAgain() {
    Bid rebid = new Bid(
        2L,
        1L,
        1L, // same bidder
        15.0,
        LocalDateTime.now()
    );

    InvalidBidException exception = assertThrows(
        InvalidBidException.class,
        () -> auction.addBid(rebid)
    );

    assertTrue(
        exception.getMessage().contains("Leading bidder cannot place another bid")
    );

    assertEquals(1, auction.getBids().size());
  }

  @Test
  public void testDifferentBidderCanStillBid() {
    Bid validBid = new Bid(
        2L,
        1L,
        2L, // different bidder
        15.0,
        LocalDateTime.now()
    );

    auction.addBid(validBid);

    assertEquals(2, auction.getBids().size());
  }
}

