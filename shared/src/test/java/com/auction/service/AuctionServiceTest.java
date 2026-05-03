package com.auction.service;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import com.auction.manager.AuctionManager;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.repository.AuctionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class AuctionServiceTest {

    private static final long NEW_AUCTION_ID = 3L;
    private static final long NEW_ITEM_ID = 202L;

    private AuctionServiceImpl auctionService;

    // =========================================================
    // STUB NỘI BỘ: Giả lập AuctionRepository để test không cần I/O thật
    // Đây là một "Fake" (test double) đơn giản, không phụ thuộc Mockito.
    // =========================================================
    private static class FakeAuctionRepository implements AuctionRepository {

        private final Map<Long, Auction> store = new HashMap<>();

        @Override
        public Map<Long, Auction> load() {
            // Trả về một bản sao để AuctionServiceImpl có thể putAll() vào map nội bộ
            return new HashMap<>(store);
        }

        @Override
        public void save(Collection<Auction> auctions) {
            // Giả lập save: lưu vào in-memory store, không ghi file
            store.clear();
            if (auctions != null) {
                for (Auction a : auctions) {
                    store.put(a.getId(), a);
                }
            }
        }

        /** Hàm tiện ích: seed sẵn dữ liệu để AuctionServiceImpl load lên khi khởi tạo */
        public void seed(Auction auction) {
            store.put(auction.getId(), auction);
        }
    }

    private FakeAuctionRepository fakeRepo;

    @BeforeEach
    void setUp() {
        fakeRepo = new FakeAuctionRepository();

        // --- Seed Auction 1: FINISHED (phiên đã kết thúc) ---
        Auction closedAuction = new Auction(
                1L, 100L,
                LocalDateTime.now().minusDays(2),
                LocalDateTime.now().minusDays(1),
                AuctionStatus.FINISHED
        );
        fakeRepo.seed(closedAuction);

        // --- Seed Auction 2: RUNNING (phiên đang chạy), giá hiện tại 1000.0 ---
        Auction runningAuction = new Auction(
                2L, 101L,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        runningAuction.addBid(new Bid(10L, 2L, 88L, 1000.0, LocalDateTime.now()));
        fakeRepo.seed(runningAuction);

        // Khởi tạo service với repository giả (KHÔNG truyền null nữa!)
        // Service sẽ gọi fakeRepo.load() trong constructor → load đúng 2 auction trên
        auctionService = new AuctionServiceImpl(fakeRepo);
    }

    @AfterEach
    void tearDown() {
        AuctionManager.getInstance().reset();
    }

    // =========================================================
    // TEST 1: Phiên đã đóng → phải ném AuctionClosedException
    // =========================================================
    @Test
    void testPlaceBid_ThrowsAuctionClosedException() {
        // Auction 1 đang FINISHED, thử đặt giá vào → phải bị chặn
        // AuctionServiceImpl kiểm tra status RUNNING → ném IllegalStateException
        // hoặc auction.addBid() ném AuctionClosedException.
        // Tuỳ implementation, ta kiểm tra bao quát cả hai:
        Exception ex = assertThrows(Exception.class, () ->
                auctionService.placeBid(1L, 99L, 500.0),
                "Phải báo lỗi khi phiên đấu giá không ở trạng thái RUNNING"
        );

        // Đảm bảo lỗi ném ra là AuctionClosedException hoặc IllegalStateException (do state check)
        boolean isExpectedType = (ex instanceof AuctionClosedException)
                || (ex instanceof IllegalStateException);
        assertTrue(isExpectedType,
                "Lỗi phải là AuctionClosedException hoặc IllegalStateException, nhưng nhận được: "
                        + ex.getClass().getSimpleName());
    }

    // =========================================================
    // TEST 2: Giá đặt thấp hơn giá hiện tại → phải ném InvalidBidException
    // =========================================================
    @Test
    void testPlaceBid_ThrowsInvalidBidException_WhenPriceTooLow() {
        // Auction 2 đang RUNNING, giá cao nhất = 1000.0
        // Đặt 500.0 < 1000.0 → phải bị từ chối
        assertThrows(InvalidBidException.class, () ->
                        auctionService.placeBid(2L, 99L, 500.0),
                "Phải ném InvalidBidException khi giá đặt thấp hơn giá cao nhất hiện tại"
        );
    }

    // =========================================================
    // TEST 3 (Happy Path): Đặt giá hợp lệ → thành công, không ném exception
    // =========================================================
    @Test
    void testPlaceBid_Success() {
        // Auction 2 đang RUNNING, giá cao nhất = 1000.0
        // Đặt 1500.0 > 1000.0 → hợp lệ, không được ném bất kỳ exception nào
        assertDoesNotThrow(() ->
                        auctionService.placeBid(2L, 99L, 1500.0),
                "Không được ném exception khi đặt giá hợp lệ"
        );

        Auction auction = auctionService.getAuctionById(2L);

        assertEquals(2, auction.getBids().size(),
                "Sau placeBid thành công, số bid phải tăng thêm 1");

        Bid latestBid = auction.getBids().get(auction.getBids().size() - 1);
        assertEquals(1500.0, latestBid.getAmount(), 0.001,
                "Amount của bid mới phải là 1500.0");

        double highestBidAmount = auction.getBids().stream()
                .mapToDouble(Bid::getAmount)
                .max()
                .orElse(0.0);
        assertEquals(1500.0, highestBidAmount, 0.001,
                "Highest bid/current price phải cập nhật về 1500.0 sau bid thành công");
    }

    @Test
    void testCreateAuction_Success() {
        LocalDateTime startTime = LocalDateTime.now().plusHours(2);
        LocalDateTime endTime = LocalDateTime.now().plusHours(4);

        assertDoesNotThrow(() ->
                        auctionService.createAuction(NEW_AUCTION_ID, NEW_ITEM_ID, startTime, endTime),
                "Không được ném exception khi tạo auction hợp lệ"
        );

        Auction createdAuction = auctionService.getAuctionById(NEW_AUCTION_ID);

        assertEquals(NEW_AUCTION_ID, createdAuction.getId(),
                "Auction mới phải có id đúng");
        assertEquals(NEW_ITEM_ID, createdAuction.getItemId(),
                "Auction mới phải có itemId đúng");
        assertEquals(AuctionStatus.OPEN, createdAuction.getStatus(),
                "Auction mới tạo với startTime tương lai phải ở trạng thái OPEN");
    }

    @Test
    void testCloseAuction_Success() {
        assertDoesNotThrow(() -> auctionService.closeAuction(2L),
                "Không được ném exception khi đóng auction đang RUNNING có bid");

        Auction closedAuction = auctionService.getAuctionById(2L);

        assertEquals(AuctionStatus.FINISHED, closedAuction.getStatus(),
                "Auction RUNNING có bid phải chuyển sang FINISHED khi closeAuction");
    }
}
