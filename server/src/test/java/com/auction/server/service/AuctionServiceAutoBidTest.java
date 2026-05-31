package com.auction.server.service;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.AutoBid;
import com.auction.model.Bid;
import com.auction.server.manager.AuctionManager;
import com.auction.server.manager.AutoBidManager;
import com.auction.server.repository.AuctionRepository;
import com.auction.util.BidIncrementUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuctionServiceAutoBidTest {

  private static final long AUCTION_ID = 9101L;
  private static final long EXHAUSTED_AUCTION_ID = 9102L;
  private static final long AUTO_BIDDER_ID = 101L;
  private static final long MANUAL_BIDDER_ID = 202L;

  private FakeAuctionRepository repository;
  private AuctionServiceImpl service;
  private RecordingObserver observer;

  @BeforeEach
  void setUp() {
    AuctionManager.getInstance().reset();
    clearAutoBid(AUCTION_ID, AUTO_BIDDER_ID);
    clearAutoBid(EXHAUSTED_AUCTION_ID, AUTO_BIDDER_ID);

    repository = new FakeAuctionRepository();
    repository.seed(runningAuction(AUCTION_ID));
    repository.seed(runningAuction(EXHAUSTED_AUCTION_ID));
    service = new AuctionServiceImpl(repository);
    observer = new RecordingObserver();
    service.addObserver(observer);
  }

  @AfterEach
  void tearDown() {
    AuctionManager.getInstance().reset();
    clearAutoBid(AUCTION_ID, AUTO_BIDDER_ID);
    clearAutoBid(EXHAUSTED_AUCTION_ID, AUTO_BIDDER_ID);
  }

  @Test
  void manualBidTriggersActiveAutoBidAndPersistsResult() {
    double expectedAutoBidAmount = nextBidAmount(100.0, 10.0);
    AutoBidManager.getInstance().addAutoBids(new AutoBid(AUTO_BIDDER_ID, AUCTION_ID,
        expectedAutoBidAmount + 100.0));

    service.placeBid(AUCTION_ID, MANUAL_BIDDER_ID, 100.0);

    Auction updatedAuction = service.getAuctionById(AUCTION_ID);
    Bid highestBid = updatedAuction.getHighestBid();
    assertNotNull(highestBid);
    assertEquals(AUTO_BIDDER_ID, highestBid.getBidderId());
    assertEquals(expectedAutoBidAmount, highestBid.getAmount(), 0.001);
    assertEquals(2, updatedAuction.getBids().size());

    Auction persistedAuction = repository.load().get(AUCTION_ID);
    assertNotNull(persistedAuction.getHighestBid());
    assertEquals(expectedAutoBidAmount, persistedAuction.getHighestBid().getAmount(), 0.001);

    assertTrue(observer.bidEvents.contains(new BidEvent(AUCTION_ID, MANUAL_BIDDER_ID, 100.0)));
    assertTrue(observer.bidEvents.contains(new BidEvent(AUCTION_ID, AUTO_BIDDER_ID, expectedAutoBidAmount)));
  }

  @Test
  void triggerAutoBidsRemovesExhaustedBidAndNotifiesObserver() {
    AutoBidManager.getInstance().addAutoBids(new AutoBid(AUTO_BIDDER_ID, EXHAUSTED_AUCTION_ID, 105.0));
    double expectedNextBidAmount = nextBidAmount(100.0, 10.0);

    service.triggerAutoBids(EXHAUSTED_AUCTION_ID);

    assertTrue(AutoBidManager.getInstance().getAutoBidsForAuction(EXHAUSTED_AUCTION_ID).isEmpty());
    assertEquals(1, observer.outbidEvents.size());

    OutbidEvent event = observer.outbidEvents.get(0);
    assertEquals(EXHAUSTED_AUCTION_ID, event.auctionId);
    assertEquals(AUTO_BIDDER_ID, event.userId);
    assertEquals(100.0, event.currentPrice, 0.001);
    assertEquals(expectedNextBidAmount, event.nextBidAmount, 0.001);
    assertEquals(105.0, event.maxAmount, 0.001);
    assertFalse(event.leader);
  }

  @Test
  void triggerAutoBidsDoesNothingForMissingAuction() {
    service.triggerAutoBids(-1L);

    assertTrue(observer.bidEvents.isEmpty());
    assertTrue(observer.outbidEvents.isEmpty());
  }

  @Test
  void triggerAutoBidsObserverExceptionStillRemovesExhaustedBid() {
    AutoBidManager.getInstance().addAutoBids(new AutoBid(AUTO_BIDDER_ID, EXHAUSTED_AUCTION_ID, 105.0));

    service.removeObserver(observer);
    service.addObserver(new RecordingObserver() {
      @Override
      public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                                  double nextBidAmount, double maxAmount, boolean isLeader) {
        throw new RuntimeException("observer crashed");
      }
    });

    assertDoesNotThrow(() -> service.triggerAutoBids(EXHAUSTED_AUCTION_ID));
    assertTrue(AutoBidManager.getInstance().getAutoBidsForAuction(EXHAUSTED_AUCTION_ID).isEmpty());
  }

  private static Auction runningAuction(long auctionId) {
    return new Auction(auctionId, auctionId + 100L, 100.0, 10.0,
        LocalDateTime.now().minusMinutes(1),
        LocalDateTime.now().plusHours(1),
        AuctionStatus.RUNNING);
  }

  private static double nextBidAmount(double currentPrice, double minStep) {
    return currentPrice + Math.max(BidIncrementUtil.calculateIncrement(currentPrice), minStep);
  }

  private static void clearAutoBid(long auctionId, long userId) {
    AutoBidManager.getInstance().removeAutoBid(auctionId, userId);
  }

  private static class FakeAuctionRepository implements AuctionRepository {
    private final Map<Long, Auction> store = new HashMap<>();

    @Override
    public Map<Long, Auction> load() {
      return new HashMap<>(store);
    }

    @Override
    public void save(Collection<Auction> auctions) {
      store.clear();
      if (auctions != null) {
        for (Auction auction : auctions) {
          store.put(auction.getId(), new Auction(auction));
        }
      }
    }

    void seed(Auction auction) {
      store.put(auction.getId(), auction);
    }
  }

  private static class RecordingObserver implements AuctionObserver {
    private final List<BidEvent> bidEvents = new ArrayList<>();
    private final List<OutbidEvent> outbidEvents = new ArrayList<>();

    @Override
    public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
      bidEvents.add(new BidEvent(auctionId, bidderId, newPrice));
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader) {
      outbidEvents.add(new OutbidEvent(auctionId, userId, currentPrice, 0.0, 0.0, isLeader));
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                                double nextBidAmount, double maxAmount, boolean isLeader) {
      outbidEvents.add(new OutbidEvent(auctionId, userId, currentPrice,
          nextBidAmount, maxAmount, isLeader));
    }

    @Override
    public void onAuctionUpdated(Long auctionId, String eventType) {
      // not used in these tests
    }

    @Override
    public boolean isWatching(Long auctionId) {
      return false;
    }

    @Override
    public Long getUserId() {
      return null;
    }

    @Override
    public void onNotification(String title, String message, boolean forceLogout) {
      // not used in these tests
    }
  }

  private static class BidEvent {
    private final Long auctionId;
    private final Long bidderId;
    private final double newPrice;

    private BidEvent(Long auctionId, Long bidderId, double newPrice) {
      this.auctionId = auctionId;
      this.bidderId = bidderId;
      this.newPrice = newPrice;
    }

    @Override
    public boolean equals(Object other) {
      if (!(other instanceof BidEvent bidEvent)) {
        return false;
      }
      return auctionId.equals(bidEvent.auctionId)
          && bidderId.equals(bidEvent.bidderId)
          && Double.compare(newPrice, bidEvent.newPrice) == 0;
    }

    @Override
    public int hashCode() {
      return java.util.Objects.hash(auctionId, bidderId, newPrice);
    }
  }

  private static class OutbidEvent {
    private final Long auctionId;
    private final Long userId;
    private final double currentPrice;
    private final double nextBidAmount;
    private final double maxAmount;
    private final boolean leader;

    private OutbidEvent(Long auctionId, Long userId, double currentPrice,
                        double nextBidAmount, double maxAmount, boolean leader) {
      this.auctionId = auctionId;
      this.userId = userId;
      this.currentPrice = currentPrice;
      this.nextBidAmount = nextBidAmount;
      this.maxAmount = maxAmount;
      this.leader = leader;
    }
  }
}
