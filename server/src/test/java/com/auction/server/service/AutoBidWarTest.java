package com.auction.server.service;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.AutoBid;
import com.auction.model.Bid;
import com.auction.server.manager.AuctionManager;
import com.auction.server.manager.AutoBidManager;
import com.auction.server.repository.AuctionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AutoBidWarTest {

    private AuctionServiceImpl auctionService;
    private RecordingObserver observer;
    private static final long AUCTION_ID = 1L;
    private static final long ITEM_ID = 100L;

    private static class FakeAuctionRepository implements AuctionRepository {
        private final Map<Long, Auction> store = new HashMap<>();

        @Override
        public Map<Long, Auction> load() {
            return store;
        }

        @Override
        public void save(Collection<Auction> auctions) {
            for (Auction a : auctions) {
                store.put(a.getId(), a);
            }
        }
    }

    private static class RecordingObserver implements AuctionObserver {
        List<OutbidEvent> outbidEvents = new ArrayList<>();

        @Override
        public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
        }

        @Override
        public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader) {
        }

        @Override
        public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                                   double nextBid, boolean isLeader) {
        }

        @Override
        public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                                   double nextBid, double maxAmount, boolean isLeader) {
            System.out.println("[Test Observer] Received Outbid: User=" + userId + ", Max=" + maxAmount);
            outbidEvents.add(new OutbidEvent(auctionId, userId, currentPrice, nextBid, maxAmount, isLeader));
        }

        @Override
        public void onAuctionUpdated(Long auctionId, String eventType) {
        }

        @Override
        public boolean isWatching(Long auctionId) {
            return true;
        }
    }

    private static class OutbidEvent {
        Long auctionId;
        Long userId;
        double currentPrice;
        double nextBid;
        double maxAmount;
        boolean isLeader;

        OutbidEvent(Long auctionId, Long userId, double currentPrice,
                    double nextBid, double maxAmount, boolean isLeader) {
            this.auctionId = auctionId;
            this.userId = userId;
            this.currentPrice = currentPrice;
            this.nextBid = nextBid;
            this.maxAmount = maxAmount;
            this.isLeader = isLeader;
        }
    }

    @BeforeEach
    void setUp() {
        AuctionManager.getInstance().reset();
        AutoBidManager.getInstance().reset();

        FakeAuctionRepository repo = new FakeAuctionRepository();
        Auction auction = new Auction(AUCTION_ID, ITEM_ID, 10000.0, 1000.0,
                LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1), AuctionStatus.RUNNING);
        repo.save(List.of(auction));

        auctionService = new AuctionServiceImpl(repo, null);
        observer = new RecordingObserver();
        auctionService.addObserver(observer);
    }

    @AfterEach
    void tearDown() {
        AuctionManager.getInstance().reset();
        AutoBidManager.getInstance().reset();
    }

    @Test
    void testAutoBidWarSettlesCorrectly() {
        // User 1: Max 50,000
        // User 2: Max 70,000
        // Initial price: 10,000. Step: 5,000

        AutoBidManager.getInstance().addAutoBids(new AutoBid(1L, AUCTION_ID, 50000.0));
        AutoBidManager.getInstance().addAutoBids(new AutoBid(2L, AUCTION_ID, 70000.0));

        auctionService.triggerAutoBids(AUCTION_ID);

        Auction auction = auctionService.getAuctionById(AUCTION_ID);
        Bid highestBid = auction.getHighestBid();

        // Expected sequence:
        // 1. User 1 bids 15,000 (10,000 + 5,000)
        // 2. User 2 bids 20,000 (15,000 + 5,000)
        // ...
        // User 1 Max is 50,000.
        // If User 1 bids 50,000, User 2 will bid 55,000.
        // At 55,000, User 1 is outbid and exhausted.

        assertTrue(highestBid.getAmount() >= 50000.0);
        assertEquals(50000.0, highestBid.getAmount());
        assertEquals(2L, highestBid.getBidderId(), "User 2 should be the leader");

        // Verify User 1 received outbid notification
        OutbidEvent user1Event = observer.outbidEvents.stream()
                .filter(e -> e.userId.equals(1L))
                .findFirst().orElse(null);

        assertTrue(user1Event != null, "User 1 should be notified as outbid");
        assertEquals(50000.0, user1Event.maxAmount, "Notification should contain old max amount");
        assertTrue(user1Event.nextBid > user1Event.maxAmount, "Next bid should be above user's max");
    }

    @Test
    void testAutoBidExhaustionWhenLeader() {
        // User 1: Max 20,000. Current Price: 10,000. Step: 5,000.
        // User 1 is currently leader at 15,000.
        // User 2 bids 18,000 (manually).
        // User 1 should auto-bid to 23,000 BUT max is 20,000.
        // So User 1 is outbid even if they were leader previously.

        AutoBidManager.getInstance().addAutoBids(new AutoBid(1L, AUCTION_ID, 20000.0));

        // Trigger User 1 to lead
        auctionService.triggerAutoBids(AUCTION_ID);
        assertEquals(15000.0, auctionService.getAuctionById(AUCTION_ID).getHighestBid().getAmount());

        // Manual bid from User 2
        auctionService.placeBid(AUCTION_ID, 2L, 18000.0);

        // AuctionService.placeBid triggers triggerAutoBids internally

        Auction auction = auctionService.getAuctionById(AUCTION_ID);
        assertEquals(18000.0, auction.getHighestBid().getAmount());
        assertEquals(2L, auction.getHighestBid().getBidderId());

        // User 1 should be notified
        assertTrue(observer.outbidEvents.stream().anyMatch(e -> e.userId.equals(1L)));
    }
}
