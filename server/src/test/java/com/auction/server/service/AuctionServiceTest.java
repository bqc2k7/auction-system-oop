package com.auction.server.service;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.InvalidBidException;
import com.auction.exception.ValidationException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.model.Electronics;
import com.auction.model.AutoBid;
import com.auction.server.manager.AuctionManager;
import com.auction.server.manager.AutoBidManager;
import com.auction.server.repository.AuctionRepository;
import com.auction.util.AppConstant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AuctionServiceTest {

  public static final long ID = 1L;
  private static final long NEW_ITEM_ID = 202L;
  public static final long ITEM_ID = 100L;
  public static final long ID1 = 2L;
  public static final long ITEM_ID1 = 101L;
  private static final long SECOND_NEW_ITEM_ID = 203L;
  public static final long BIDDER_ID = 88L;
  public static final double AMOUNT = 1000.0;

  private AuctionServiceImpl auctionService;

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
        for (Auction a : auctions) {
          store.put(a.getId(), a);
        }
      }
    }

    public void seed(Auction auction) {
      store.put(auction.getId(), auction);
    }
  }

  private FakeAuctionRepository fakeRepo;
  private FakeItemService fakeItemService;

  private static class FakeItemService implements ItemService {
    private final Map<Long, Item> store = new HashMap<>();

    @Override
    public Item addItem(String type, String name, String description,
                        double startingPrice, Long ownerId) {
      throw new UnsupportedOperationException("Not used in this test");
    }

    @Override
    public Optional<Item> getItemById(Long id) {
      if (id == null) {
        return Optional.empty();
      }
      return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Item> getAllItems() {
      return List.copyOf(store.values());
    }

    @Override
    public List<Item> getItemsByOwnerId(Long ownerId) {
      return store.values().stream()
          .filter(item -> ownerId != null && ownerId.equals(item.getOwnerId()))
          .toList();
    }

    @Override
    public void deleteItem(Long id) {
      throw new UnsupportedOperationException("Not used in this test");
    }

    @Override
    public void deleteItemForOwner(Long id, Long ownerId) {
      throw new UnsupportedOperationException("Not used in this test");
    }

    @Override
    public void updateItem(Long id, Item updatedItem) {
      throw new UnsupportedOperationException("Not used in this test");
    }

    @Override
    public void updateItemForOwner(Long id, Item updatedItem, Long ownerId) {
      throw new UnsupportedOperationException("Not used in this test");
    }

    void seed(Item item) {
      store.put(item.getId(), item);
    }
  }

  @BeforeEach
  void setUp() {
    fakeRepo = new FakeAuctionRepository();
    fakeItemService = new FakeItemService();

    Auction closedAuction = new Auction(
        ID, ITEM_ID,
        LocalDateTime.now().minusDays(2),
        LocalDateTime.now().minusDays(1),
        AuctionStatus.FINISHED
    );
    fakeRepo.seed(closedAuction);

    Auction runningAuction = new Auction(
        ID1, ITEM_ID1,
        LocalDateTime.now().minusHours(1),
        LocalDateTime.now().plusHours(1),
        AuctionStatus.RUNNING
    );
    runningAuction.addBid(new Bid(10L, ID1, BIDDER_ID, AMOUNT, LocalDateTime.now()));
    fakeRepo.seed(runningAuction);

    fakeItemService.seed(new Electronics(ITEM_ID, "item-100", "desc", 1000.0, 10L));
    fakeItemService.seed(new Electronics(ITEM_ID1, "item-101", "desc", 1000.0, 10L));
    fakeItemService.seed(new Electronics(NEW_ITEM_ID, "item-202", "desc", 1200.0, 10L));
    fakeItemService.seed(new Electronics(SECOND_NEW_ITEM_ID, "item-203", "desc", 1300.0, 10L));
    fakeItemService.seed(new Electronics(999L, "item-999", "desc", 1500.0, 20L));

    auctionService = new AuctionServiceImpl(fakeRepo, fakeItemService);
  }

  @AfterEach
  void tearDown() {

    AuctionManager.getInstance().reset();

    AutoBidManager.getInstance().reset();
  }

  @Test
  void testPlaceBidThrowsAuctionClosedException() {
    Exception ex = assertThrows(AuctionClosedException.class, () ->
            auctionService.placeBid(ID, 99L, 500.0),
        "Phải báo lỗi khi phiên đấu giá không ở trạng thái RUNNING"
    );

    boolean isExpectedType = (ex instanceof AuctionClosedException)
        || (ex instanceof IllegalStateException);
    assertTrue(isExpectedType,
        "Lỗi phải là AuctionClosedException hoặc IllegalStateException, nhưng nhận được: "
            + ex.getClass().getSimpleName());
  }

  @Test
  void testPlaceBidThrowsInvalidBidExceptionWhenPriceTooLow() {
    assertThrows(InvalidBidException.class, () ->
            auctionService.placeBid(ID1, 99L, 500.0),
        "Phải ném InvalidBidException khi giá đặt thấp hơn giá cao nhất hiện tại"
    );
  }

  @Test
  void testPlaceBidThrowsInvalidBidExceptionWhenBelowMinStep() {
    Auction auction = new Auction(3L, 999L, 1000.0, 200.0,
        LocalDateTime.now().minusHours(1),
        LocalDateTime.now().plusHours(1),
        AuctionStatus.RUNNING);
    auction.addBid(new Bid(1L, 3L, 88L, 1000.0, LocalDateTime.now()));
    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    assertThrows(InvalidBidException.class, () ->
            auctionService.placeBid(3L, 99L, 1100.0),
        "Phải ném InvalidBidException khi bid không đạt current + minStep"
    );
  }

  @Test
  void testPlaceBidSuccess() {
    assertDoesNotThrow(() ->
            auctionService.placeBid(ID1, 99L, 1500.0),
        "Không được ném exception khi đặt giá hợp lệ"
    );

    Auction auction = auctionService.getAuctionById(ID1);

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
  void testCreateAuctionSuccess() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(4);

    Auction createdAuction = assertDoesNotThrow(() ->
            auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, 50.0, 10L, "SELLER"),
        "Không được ném exception khi tạo auction hợp lệ"
    );

    Auction fetchedAuction = auctionService.getAuctionById(createdAuction.getId());

    assertEquals(createdAuction.getId(), fetchedAuction.getId(),
        "Auction mới phải có id đúng");
    assertEquals(NEW_ITEM_ID, fetchedAuction.getItemId(),
        "Auction mới phải có itemId đúng");
    assertEquals(50.0, fetchedAuction.getMinStep(), 0.001,
        "Auction mới phải lưu minStep đúng");
    assertEquals(AuctionStatus.OPEN, fetchedAuction.getStatus(),
        "Auction mới tạo với startTime tương lai phải ở trạng thái OPEN");
  }

  @Test
  void testCloseAuctionSuccess() {
    assertDoesNotThrow(() -> auctionService.closeAuction(ID1),
        "Không được ném exception khi đóng auction đang RUNNING có bid");

    Auction closedAuction = auctionService.getAuctionById(ID1);

    assertEquals(AuctionStatus.FINISHED, closedAuction.getStatus(),
        "Auction RUNNING có bid phải chuyển sang FINISHED khi closeAuction");
  }

  @Test
  void testCreateAuctionGeneratesUniqueId() {
    LocalDateTime firstStartTime = LocalDateTime.now().plusHours(1);
    LocalDateTime firstEndTime = LocalDateTime.now().plusHours(2);
    LocalDateTime secondStartTime = LocalDateTime.now().plusHours(3);
    LocalDateTime secondEndTime = LocalDateTime.now().plusHours(4);

    Auction first = assertDoesNotThrow(() ->
            auctionService.createAuction(NEW_ITEM_ID, firstStartTime, firstEndTime, 50.0, 10L, "SELLER"),
        "Tạo auction đầu tiên hợp lệ không được ném exception"
    );
    Auction second = assertDoesNotThrow(() ->
            auctionService.createAuction(SECOND_NEW_ITEM_ID, secondStartTime, secondEndTime, 50.0, 10L, "SELLER"),
        "Tạo auction thứ hai hợp lệ không được ném exception"
    );

    assertTrue(!first.getId().equals(second.getId()),
        "Server phải sinh ID khác nhau cho mỗi auction mới");
  }

  @Test
  void testConcurrentBid() throws InterruptedException {
    int threadCount = 2;
    ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    CountDownLatch latch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(threadCount);

    executor.submit(() -> {
      try {
        latch.await();
        auctionService.placeBid(ID1, 101L, 1500.0);
      } catch (Exception ignored) {
      } finally {
        doneLatch.countDown();
      }
    });

    executor.submit(() -> {
      try {
        latch.await();
        auctionService.placeBid(ID1, 102L, 2000.0);
      } catch (Exception ignored) {
      } finally {
        doneLatch.countDown();
      }
    });

    latch.countDown();
    boolean finished = doneLatch.await(5, TimeUnit.SECONDS);
    executor.shutdown();

    assertTrue(finished, "Các thread test phải hoàn thành trong 5 giây");

    Auction auction = auctionService.getAuctionById(ID1);
    assertTrue(auction.getBids().size() >= 2, "Số lượng bid không được bé hơn 2");
    assertTrue(auction.getBids().size() <= 3, "Số lượng bid không được lớn hơn 3");

    double maxPrice = auction.getBids().stream().mapToDouble(Bid::getAmount).max().orElse(0.0);
    assertEquals(2000.0, maxPrice, 0.001, "Giá cao nhất phải là 2000.0");
  }

  @Test
  void testCreateAuctionPastStartTimeThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().minusHours(1);
    LocalDateTime endTime = LocalDateTime.now().plusHours(2);
    assertThrows(ValidationException.class, () ->
            auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, 50.0, 10L, "SELLER")
    );
  }

  @Test
  void testCreateAuctionEndTimeBeforeStartTimeThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(1);
    assertThrows(ValidationException.class, () ->
            auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, 50.0, 10L, "SELLER")
    );
  }

  @Test
  void testCreateAuctionEqualStartAndEndTimeThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);

    assertThrows(ValidationException.class, () ->
            auctionService.createAuction(NEW_ITEM_ID, startTime, startTime, 50.0, 10L, "SELLER")
    );
  }

  @Test
  void testCreateAuctionWithMissingItemThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    assertThrows(ValidationException.class, () ->
        auctionService.createAuction(5000L, startTime, endTime, 50.0, 10L, "SELLER"));
  }

  @Test
  void testCreateAuctionWithZeroMinStepThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    assertThrows(ValidationException.class, () ->
        auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, 0.0, 10L, "SELLER"));
  }

  @Test
  void testCreateAuctionWithNegativeMinStepThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    assertThrows(ValidationException.class, () ->
        auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, -1.0, 10L, "SELLER"));
  }

  @Test
  void testCreateAuctionWithOtherSellerItemThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    assertThrows(ValidationException.class, () ->
        auctionService.createAuction(999L, startTime, endTime, 50.0, 10L, "SELLER"));
  }

  @Test
  void testCreateAuctionWithAdminIgnoresOwnershipCheck() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    assertDoesNotThrow(() ->
        auctionService.createAuction(999L, startTime, endTime, 50.0, 999L, "ADMIN"));
  }

  @Test
  void testCreateAuctionWithAssignedItemThrowsException() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    assertDoesNotThrow(() ->
        auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, 50.0, 10L, "SELLER"));

    assertThrows(ValidationException.class, () ->
        auctionService.createAuction(NEW_ITEM_ID, startTime.plusHours(2), endTime.plusHours(2), 50.0, 10L, "SELLER"));
  }

  @Test
  void testUpdateOpenAuctionForOwnerSuccess() {
    Auction auction = auctionService.createAuction(NEW_ITEM_ID, LocalDateTime.now().plusHours(2),
        LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");
    LocalDateTime newStart = LocalDateTime.now().plusHours(4);
    LocalDateTime newEnd = LocalDateTime.now().plusHours(5);

    assertDoesNotThrow(() ->
        auctionService.updateAuction(auction.getId(), newStart, newEnd, 75.0, 10L, "SELLER"));

    Auction updatedAuction = auctionService.getAuctionById(auction.getId());
    assertEquals(75.0, updatedAuction.getMinStep(), 0.001);
    assertEquals(newStart, updatedAuction.getStartTime());
  }

  @Test
  void testUpdateAuctionForOtherSellerThrowsException() {
    Auction auction = auctionService.createAuction(NEW_ITEM_ID, LocalDateTime.now().plusHours(2),
        LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");

    assertThrows(ValidationException.class, () ->
        auctionService.updateAuction(auction.getId(), LocalDateTime.now().plusHours(4),
            LocalDateTime.now().plusHours(5), 75.0, 20L, "SELLER"));
  }

  @Test
  void testUpdateRunningAuctionThrowsException() {
    assertThrows(AuctionClosedException.class, () ->
        auctionService.updateAuction(ID1, LocalDateTime.now().plusHours(4),
            LocalDateTime.now().plusHours(5), 75.0, 10L, "SELLER"));
  }

  @Test
  void testDeleteOpenAuctionForOwnerSuccess() {
    Auction auction = auctionService.createAuction(NEW_ITEM_ID, LocalDateTime.now().plusHours(2),
        LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");

    assertDoesNotThrow(() -> auctionService.deleteAuction(auction.getId(), 10L, "SELLER"));
    assertThrows(ValidationException.class, () -> auctionService.getAuctionById(auction.getId()));
  }

  @Test
  void testPlaceBidPersistsUpdatedHighestBidToRepository() {
    auctionService.placeBid(ID1, 99L, 1500.0);

    Auction persistedAuction = fakeRepo.load().get(ID1);
    assertNotNull(persistedAuction);
    assertNotNull(persistedAuction.getHighestBid());
    assertEquals(1500.0, persistedAuction.getHighestBid().getAmount(), 0.001);
  }

  @Test
  void testUpdateAuctionPersistsUpdatedFieldsToRepository() {
    Auction createdAuction = auctionService.createAuction(NEW_ITEM_ID,
        LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");
    LocalDateTime updatedStart = LocalDateTime.now().plusHours(4);
    LocalDateTime updatedEnd = LocalDateTime.now().plusHours(5);

    auctionService.updateAuction(createdAuction.getId(), updatedStart, updatedEnd, 75.0, 10L, "SELLER");

    Auction persistedAuction = fakeRepo.load().get(createdAuction.getId());
    assertNotNull(persistedAuction);
    assertEquals(updatedStart, persistedAuction.getStartTime());
    assertEquals(updatedEnd, persistedAuction.getEndTime());
    assertEquals(75.0, persistedAuction.getMinStep(), 0.001);
  }

  @Test
  void testDeleteAuctionRemovesFromRepository() {
    Auction createdAuction = auctionService.createAuction(NEW_ITEM_ID,
        LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");

    auctionService.deleteAuction(createdAuction.getId(), 10L, "SELLER");

    assertTrue(!fakeRepo.load().containsKey(createdAuction.getId()));
  }

  @Test
  void testGetAllAuctionsRefreshesStatusPersistsAndNotifiesStatusChanged() {
    Auction expiringAuction = new Auction(300L, 700L, 1000.0, 50.0,
        LocalDateTime.now().minusHours(2),
        LocalDateTime.now().minusMinutes(1),
        AuctionStatus.RUNNING);
    fakeRepo.seed(expiringAuction);
    AuctionManager.getInstance().upsertAuction(expiringAuction);

    RecordingObserver observer = new RecordingObserver();
    auctionService.addObserver(observer);

    Collection<Auction> auctions = auctionService.getAllAuctions();

    Auction updatedAuction = auctions.stream()
        .filter(auction -> Long.valueOf(300L).equals(auction.getId()))
        .findFirst()
        .orElseThrow();
    assertEquals(AuctionStatus.CANCELED, updatedAuction.getStatus());
    assertEquals("STATUS_CHANGED", observer.events.stream()
        .filter(event -> Long.valueOf(300L).equals(event.auctionId))
        .findFirst()
        .orElseThrow().eventType);

    Auction persistedAuction = fakeRepo.load().get(300L);
    assertNotNull(persistedAuction);
    assertEquals(AuctionStatus.CANCELED, persistedAuction.getStatus());
  }

  @Test
  void testGetAuctionByIdRefreshesStatusAndNotifiesStatusChanged() {
    Auction expiringAuction = new Auction(301L, 701L, 1000.0, 50.0,
        LocalDateTime.now().minusHours(2),
        LocalDateTime.now().minusMinutes(1),
        AuctionStatus.RUNNING);
    fakeRepo.seed(expiringAuction);
    AuctionManager.getInstance().upsertAuction(expiringAuction);

    RecordingObserver observer = new RecordingObserver();
    auctionService.addObserver(observer);

    Auction fetchedAuction = auctionService.getAuctionById(301L);

    assertEquals(AuctionStatus.CANCELED, fetchedAuction.getStatus());
    assertTrue(observer.events.stream().anyMatch(event ->
        Long.valueOf(301L).equals(event.auctionId) && "STATUS_CHANGED".equals(event.eventType)));
  }

  @Test
  void testObserverReceivesCreatedUpdatedDeletedAndStatusChangedEvents() {
    RecordingObserver observer = new RecordingObserver();
    auctionService.addObserver(observer);

    Auction createdAuction = auctionService.createAuction(NEW_ITEM_ID,
        LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");
    auctionService.updateAuction(createdAuction.getId(),
        LocalDateTime.now().plusHours(4), LocalDateTime.now().plusHours(5), 75.0, 10L, "SELLER");
    auctionService.deleteAuction(createdAuction.getId(), 10L, "SELLER");

    Auction expiringAuction = new Auction(302L, 702L, 1000.0, 50.0,
        LocalDateTime.now().minusHours(2),
        LocalDateTime.now().minusMinutes(1),
        AuctionStatus.RUNNING);
    fakeRepo.seed(expiringAuction);
    AuctionManager.getInstance().upsertAuction(expiringAuction);
    auctionService.getAuctionById(302L);

    List<String> eventTypes = observer.events.stream().map(event -> event.eventType).toList();
    assertTrue(eventTypes.contains("CREATED"));
    assertTrue(eventTypes.contains("UPDATED"));
    assertTrue(eventTypes.contains("DELETED"));
    assertTrue(eventTypes.contains("STATUS_CHANGED"));
  }

  @Test
  void testDeleteFinishedAuctionThrowsException() {
    assertThrows(ValidationException.class, () -> auctionService.deleteAuction(ID, 10L, "SELLER"));
  }

  @Test
  void testAdminCanUpdateAndDeleteOpenAuction() {
    Auction auction = auctionService.createAuction(999L, LocalDateTime.now().plusHours(2),
        LocalDateTime.now().plusHours(3), 50.0, 999L, "ADMIN");

    assertDoesNotThrow(() ->
        auctionService.updateAuction(auction.getId(), LocalDateTime.now().plusHours(4),
            LocalDateTime.now().plusHours(5), 75.0, 999L, "ADMIN"));
    assertDoesNotThrow(() -> auctionService.deleteAuction(auction.getId(), 999L, "ADMIN"));
  }

  @Test
  void testAdminCanCancelRunningAuctionAndPersistCanceledStatus() {
    assertDoesNotThrow(() -> auctionService.cancelAuction(ID1, 1L, "ADMIN"));

    Auction canceledAuction = auctionService.getAuctionById(ID1);
    assertEquals(AuctionStatus.CANCELED, canceledAuction.getStatus());

    Auction persistedAuction = fakeRepo.load().get(ID1);
    assertNotNull(persistedAuction);
    assertEquals(AuctionStatus.CANCELED, persistedAuction.getStatus());
  }

  @Test
  void testNonAdminCancelAuctionThrowsException() {
    assertThrows(ValidationException.class, () -> auctionService.cancelAuction(ID1, 10L, "SELLER"));
  }

  @Test
  void testCanceledAuctionRejectsNewBid() {
    auctionService.cancelAuction(ID1, 1L, "ADMIN");

    assertThrows(AuctionClosedException.class, () -> auctionService.placeBid(ID1, 99L, 1500.0));
  }

  @Test
  void testConcurrentCreateAuctionDifferentItemsProduceUniqueIds() throws InterruptedException {
    LocalDateTime start = LocalDateTime.now().plusDays(1);
    LocalDateTime end = start.plusHours(2);

    CountDownLatch readyLatch = new CountDownLatch(2);
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(2);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    Auction[] createdAuctions = new Auction[2];
    Throwable[] failures = new Throwable[2];

    executor.submit(() -> {
      try {
        readyLatch.countDown();
        startLatch.await();
        createdAuctions[0] = auctionService.createAuction(NEW_ITEM_ID, start, end, 50.0, 10L, "SELLER");
      } catch (Throwable t) {
        failures[0] = t;
      } finally {
        doneLatch.countDown();
      }
    });

    executor.submit(() -> {
      try {
        readyLatch.countDown();
        startLatch.await();
        createdAuctions[1] = auctionService.createAuction(SECOND_NEW_ITEM_ID, start, end, 50.0, 10L, "SELLER");
      } catch (Throwable t) {
        failures[1] = t;
      } finally {
        doneLatch.countDown();
      }
    });

    assertTrue(readyLatch.await(5, TimeUnit.SECONDS), "Hai thread phải sẵn sàng trong 5 giây");
    startLatch.countDown();
    assertTrue(doneLatch.await(5, TimeUnit.SECONDS), "Hai thread phải hoàn thành trong 5 giây");
    executor.shutdown();

    assertEquals(null, failures[0], "Thread tạo auction item đầu tiên không được fail");
    assertEquals(null, failures[1], "Thread tạo auction item thứ hai không được fail");
    assertNotNull(createdAuctions[0], "Auction thứ nhất phải được tạo thành công");
    assertNotNull(createdAuctions[1], "Auction thứ hai phải được tạo thành công");
    assertTrue(!createdAuctions[0].getId().equals(createdAuctions[1].getId()),
        "Hai auction tạo đồng thời cho item khác nhau phải có ID khác nhau");

    Collection<Auction> allAuctions = AuctionManager.getInstance().getAllAuctions();
    long newAuctionCount = allAuctions.stream()
        .filter(auction -> NEW_ITEM_ID == auction.getItemId() || SECOND_NEW_ITEM_ID == auction.getItemId())
        .count();
    assertEquals(2L, newAuctionCount,
        "Manager phải có đúng 2 auction mới cho hai item khác nhau");

    long persistedNewAuctionCount = fakeRepo.load().values().stream()
        .filter(auction -> NEW_ITEM_ID == auction.getItemId() || SECOND_NEW_ITEM_ID == auction.getItemId())
        .count();
    assertEquals(2L, persistedNewAuctionCount,
        "Repository phải persist đúng 2 auction mới cho hai item khác nhau");
  }

  @Test
  void testConcurrentCreateAuctionSameItemAllowsExactlyOneSuccess() throws InterruptedException {
    LocalDateTime start = LocalDateTime.now().plusDays(1);
    LocalDateTime end = start.plusHours(2);

    CountDownLatch readyLatch = new CountDownLatch(2);
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(2);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    Auction[] createdAuctions = new Auction[2];
    Throwable[] failures = new Throwable[2];

    executor.submit(() -> {
      try {
        readyLatch.countDown();
        startLatch.await();
        createdAuctions[0] = auctionService.createAuction(NEW_ITEM_ID, start, end, 50.0, 10L, "SELLER");
      } catch (Throwable t) {
        failures[0] = t;
      } finally {
        doneLatch.countDown();
      }
    });

    executor.submit(() -> {
      try {
        readyLatch.countDown();
        startLatch.await();
        createdAuctions[1] = auctionService.createAuction(NEW_ITEM_ID, start, end, 50.0, 10L, "SELLER");
      } catch (Throwable t) {
        failures[1] = t;
      } finally {
        doneLatch.countDown();
      }
    });

    assertTrue(readyLatch.await(5, TimeUnit.SECONDS), "Hai thread phải sẵn sàng trong 5 giây");
    startLatch.countDown();
    assertTrue(doneLatch.await(5, TimeUnit.SECONDS), "Hai thread phải hoàn thành trong 5 giây");
    executor.shutdown();

    int successCount = 0;
    int failureCount = 0;
    for (int i = 0; i < 2; i++) {
      if (createdAuctions[i] != null) {
        successCount++;
      }
      if (failures[i] != null) {
        failureCount++;
      }
    }

    assertEquals(1, successCount,
        "Hai create cùng item phải chỉ có đúng một thread thành công");
    assertEquals(1, failureCount,
        "Hai create cùng item phải chỉ có đúng một thread thất bại");

    Collection<Auction> allAuctions = AuctionManager.getInstance().getAllAuctions();
    long createdForSameItem = allAuctions.stream()
        .filter(auction -> NEW_ITEM_ID == auction.getItemId())
        .count();
    assertEquals(1L, createdForSameItem,
        "Manager chỉ được giữ đúng 1 auction cho item tạo đồng thời");

    long persistedForSameItem = fakeRepo.load().values().stream()
        .filter(auction -> NEW_ITEM_ID == auction.getItemId())
        .count();
    assertEquals(1L, persistedForSameItem,
        "Repository chỉ được persist đúng 1 auction cho item tạo đồng thời");
  }

  @Test
  void testConcurrentCreateFinalPersistedStateMatchesManager() throws InterruptedException {
    LocalDateTime start = LocalDateTime.now().plusDays(1);
    LocalDateTime end = start.plusHours(2);

    CountDownLatch readyLatch = new CountDownLatch(2);
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(2);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    executor.submit(() -> {
      try {
        readyLatch.countDown();
        startLatch.await();
        auctionService.createAuction(NEW_ITEM_ID, start, end, 50.0, 10L, "SELLER");
      } catch (Throwable ignored) {
      } finally {
        doneLatch.countDown();
      }
    });

    executor.submit(() -> {
      try {
        readyLatch.countDown();
        startLatch.await();
        auctionService.createAuction(SECOND_NEW_ITEM_ID, start, end, 50.0, 10L, "SELLER");
      } catch (Throwable ignored) {
      } finally {
        doneLatch.countDown();
      }
    });

    assertTrue(readyLatch.await(5, TimeUnit.SECONDS), "Hai thread phải sẵn sàng trong 5 giây");
    startLatch.countDown();
    assertTrue(doneLatch.await(5, TimeUnit.SECONDS), "Hai thread phải hoàn thành trong 5 giây");
    executor.shutdown();

    Map<Long, Auction> persisted = fakeRepo.load();
    Collection<Auction> inMemory = AuctionManager.getInstance().getAllAuctions();

    assertEquals(inMemory.size(), persisted.size(),
        "Số lượng auction persisted phải bằng số lượng auction trong manager sau concurrent create");

    for (Auction auction : inMemory) {
      assertTrue(persisted.containsKey(auction.getId()),
          "Mỗi auction trong manager phải tồn tại trong persisted store");
      assertEquals(auction.getItemId(), persisted.get(auction.getId()).getItemId(),
          "ItemId persisted phải đồng bộ với manager cho từng auction");
    }
  }

  private static class RecordingObserver implements AuctionObserver {
    private final List<Event> events = new ArrayList<>();

    @Override
    public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
      // not used in these tests
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader) {
      // not used in these tests
    }

    @Override
    public void onAuctionUpdated(Long auctionId, String eventType) {
      events.add(new Event(auctionId, eventType));
    }

    @Override
    public boolean isWatching(Long auctionId) {
      return false;
    }

    @Override
    public Long getUserId() {
      return 0L;
    }

    @Override
    public void onNotification(String title, String message, boolean forceLogout) {

    }
  }

  private static class Event {
    private final Long auctionId;
    private final String eventType;

    private Event(Long auctionId, String eventType) {
      this.auctionId = auctionId;
      this.eventType = eventType;
    }
  }

  // =========================
// ANTI SNIPING
// =========================

  @Test
  void shouldExtendAuctionWhenRemainingTimeWithinThreshold() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        1L,
        1L,
        100.0,
        10.0,
        now.minusMinutes(10),
        now.plusSeconds(30), // remaining = 30s
        AuctionStatus.OPEN
    );

    auctionService.antiSniping(auction, now);

    // original end time + 120 seconds
    assertEquals(
        now.plusSeconds(30 + AppConstant.ANTI_SNIPING_EXTENSION_SECONDS),
        auction.getEndTime()
    );
  }

  @Test
  void shouldNotExtendAuctionWhenRemainingTimeExceedsThreshold() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        1L,
        1L,
        100.0,
        10.0,
        now.minusMinutes(10),
        now.plusSeconds(300), // remaining = 5 min
        AuctionStatus.OPEN
    );

    LocalDateTime originalEndTime = auction.getEndTime();

    auctionService.antiSniping(auction, now);

    assertEquals(
        originalEndTime,
        auction.getEndTime()
    );
  }

  @Test
  void shouldExtendAuctionMultipleTimesForMultipleLateBids() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        1L,
        1L,
        100.0,
        10.0,
        now.minusMinutes(10),
        now.plusSeconds(60),
        AuctionStatus.OPEN
    );

    // first extension
    auctionService.antiSniping(auction, now);

    assertEquals(
        now.plusSeconds(60 + AppConstant.ANTI_SNIPING_EXTENSION_SECONDS),
        auction.getEndTime()
    );

    // simulate another late bid near the new end
    LocalDateTime later = now.plusSeconds(60 + AppConstant.ANTI_SNIPING_EXTENSION_SECONDS);

    auctionService.antiSniping(auction, later);

    assertEquals(
        now.plusSeconds(60 + 2 * AppConstant.ANTI_SNIPING_EXTENSION_SECONDS),
        auction.getEndTime()
    );
  }

  @Test
  void shouldNotExtendAuctionWhenAlreadyExpired() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        1L,
        1L,
        100.0,
        10.0,
        now.minusMinutes(10),
        now.minusSeconds(1), // already expired
        AuctionStatus.OPEN
    );

    LocalDateTime originalEndTime = auction.getEndTime();

    auctionService.antiSniping(auction, now);

    assertEquals(
        originalEndTime,
        auction.getEndTime()
    );
  }

  @Test
  void testPlaceBidNearDeadlineExtendsAuction() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        500L,
        800L,
        1000.0,
        50.0,
        now.minusHours(1),
        now.plusSeconds(30),
        AuctionStatus.RUNNING
    );

    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    LocalDateTime originalEndTime = auction.getEndTime();

    auctionService.placeBid(500L, 99L, 1200.0);

    Auction updatedAuction = auctionService.getAuctionById(500L);

    assertEquals(
        originalEndTime.plusSeconds(
            AppConstant.ANTI_SNIPING_EXTENSION_SECONDS
        ),
        updatedAuction.getEndTime()
    );
  }

  @Test
  void testPlaceBidNearDeadlinePersistsExtendedEndTime() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        501L,
        801L,
        1000.0,
        50.0,
        now.minusHours(1),
        now.plusSeconds(30),
        AuctionStatus.RUNNING
    );

    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    LocalDateTime originalEndTime = auction.getEndTime();

    auctionService.placeBid(501L, 99L, 1200.0);

    Auction persistedAuction =
        fakeRepo.load().get(501L);

    assertNotNull(persistedAuction);

    assertEquals(
        originalEndTime.plusSeconds(
            AppConstant.ANTI_SNIPING_EXTENSION_SECONDS
        ),
        persistedAuction.getEndTime()
    );
  }

  @Test
  void testPlaceBidNearDeadlineNotifiesAntiSnipingExtendedEvent() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        502L,
        802L,
        1000.0,
        50.0,
        now.minusHours(1),
        now.plusSeconds(30),
        AuctionStatus.RUNNING
    );

    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    RecordingObserver observer =
        new RecordingObserver();

    auctionService.addObserver(observer);

    auctionService.placeBid(502L, 99L, 1200.0);

    assertTrue(
        observer.events.stream().anyMatch(event ->
            Long.valueOf(502L).equals(event.auctionId)
                && "ANTI_SNIPING_EXTENDED".equals(event.eventType)
        )
    );
  }

  @Test
  void testAutoBidNearDeadlineExtendsAuction() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        503L,
        803L,
        1000.0,
        50.0,
        now.minusHours(1),
        now.plusSeconds(30),
        AuctionStatus.RUNNING
    );

    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    AutoBidManager autoBidManager =
        AutoBidManager.getInstance();

    autoBidManager.addAutoBids(
        new AutoBid(
            503L,
            200L,
            2000.0
        )
    );

    LocalDateTime originalEndTime =
        auction.getEndTime();

    // manual bid triggers auto-bid war
    auctionService.placeBid(
        503L,
        100L,
        1200.0
    );

    Auction updatedAuction =
        auctionService.getAuctionById(503L);

    assertEquals(
        originalEndTime.plusSeconds(
            AppConstant.ANTI_SNIPING_EXTENSION_SECONDS
        ),
        updatedAuction.getEndTime()
    );
  }

  @Test
  void testAutoBidNearDeadlineNotifiesAntiSnipingExtendedEvent() {
    LocalDateTime now = LocalDateTime.now();

    Auction auction = new Auction(
        504L,
        804L,
        1000.0,
        50.0,
        now.minusHours(1),
        now.plusSeconds(30),
        AuctionStatus.RUNNING
    );

    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    AutoBidManager autoBidManager =
        AutoBidManager.getInstance();

    autoBidManager.addAutoBids(
        new AutoBid(
            504L,
            200L,
            2000.0
        )
    );

    RecordingObserver observer =
        new RecordingObserver();

    auctionService.addObserver(observer);

    auctionService.placeBid(
        504L,
        100L,
        1200.0
    );

    assertTrue(
        observer.events.stream().anyMatch(event ->
            Long.valueOf(504L).equals(event.auctionId)
                && "ANTI_SNIPING_EXTENDED".equals(event.eventType)
        )
    );
  }

  @Test
  void testNotifyAuctionUpdatedObserverExceptionDoesNotBreakCreateAuctionFlow() {
    LocalDateTime startTime = LocalDateTime.now().plusHours(2);
    LocalDateTime endTime = LocalDateTime.now().plusHours(3);

    AuctionObserver brokenObserver = new RecordingObserver() {
      @Override
      public void onAuctionUpdated(Long auctionId, String eventType) {
        throw new RuntimeException("observer crashed");
      }
    };

    assertDoesNotThrow(() -> {
      auctionService.addObserver(brokenObserver);
      auctionService.createAuction(NEW_ITEM_ID, startTime, endTime, 50.0, 10L, "SELLER");
    });
  }

  @Test
  void testCancelAuctionsBySellerHandlesNullSellerId() {
    assertDoesNotThrow(() -> auctionService.cancelAuctionsBySeller(null));
  }

  @Test
  void testRemoveBidsByBidderThrowsValidationExceptionWhenBidderIdIsNull() {
    assertThrows(ValidationException.class, () -> auctionService.removeBidsByBidder(null));
  }

  @Test
  void testPayAuctionThrowsValidationExceptionWhenNoWinner() {
    assertThrows(ValidationException.class, () -> auctionService.payAuction(1L, 88L));
  }

  @Test
  void testPayAuctionSuccess() {
    Auction auction = new Auction(
        55L, ITEM_ID,
        LocalDateTime.now().minusHours(1),
        LocalDateTime.now().plusHours(1),
        AuctionStatus.RUNNING
    );
    auction.addBid(new Bid(10L, 55L, BIDDER_ID, 2000.0, LocalDateTime.now()));
    auction.setEndTime(LocalDateTime.now().minusSeconds(1));
    auction.close();
    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    assertDoesNotThrow(() -> auctionService.payAuction(55L, BIDDER_ID));

    Auction paidAuction = auctionService.getAuctionById(55L);
    assertEquals(AuctionStatus.PAID, paidAuction.getStatus());
  }

  @Test
  void testPayAuctionThrowsValidationExceptionWhenNotWinner() {
    Auction auction = new Auction(
        56L, ITEM_ID,
        LocalDateTime.now().minusHours(1),
        LocalDateTime.now().plusHours(1),
        AuctionStatus.RUNNING
    );
    auction.addBid(new Bid(10L, 56L, BIDDER_ID, 2000.0, LocalDateTime.now()));
    auction.setEndTime(LocalDateTime.now().minusSeconds(1));
    auction.close();
    fakeRepo.seed(auction);
    AuctionManager.getInstance().upsertAuction(auction);

    assertThrows(ValidationException.class, () -> auctionService.payAuction(56L, 99L));
  }

  @Test
  void testUpdateAuctionThreeArgsSuccess() {
    Auction auction = auctionService.createAuction(NEW_ITEM_ID, LocalDateTime.now().plusHours(2),
        LocalDateTime.now().plusHours(3), 50.0, 10L, "SELLER");
    LocalDateTime newStart = LocalDateTime.now().plusHours(4);
    LocalDateTime newEnd = LocalDateTime.now().plusHours(5);

    assertDoesNotThrow(() -> auctionService.updateAuction(auction.getId(), newStart, newEnd));

    Auction updatedAuction = auctionService.getAuctionById(auction.getId());
    assertEquals(newStart, updatedAuction.getStartTime());
    assertEquals(newEnd, updatedAuction.getEndTime());
  }

  @Test
  void testRemoveBidsByBidderSuccess() {
    Auction auction = auctionService.getAuctionById(ID1);
    assertEquals(1, auction.getBids().size());

    assertDoesNotThrow(() -> auctionService.removeBidsByBidder(BIDDER_ID));

    Auction updated = auctionService.getAuctionById(ID1);
    assertEquals(0, updated.getBids().size());
  }

  @Test
  void testObserverExceptionInOnBidPlacedDoesNotBreakFlow() {
    AuctionObserver brokenObserver = new RecordingObserver() {
      @Override
      public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
        throw new RuntimeException("observer crashed");
      }
    };
    auctionService.addObserver(brokenObserver);
    assertDoesNotThrow(() -> auctionService.placeBid(ID1, 99L, 1500.0));
  }

  @Test
  void testObserverExceptionInOnAutoBidOutbidDoesNotBreakFlow() {
    AuctionObserver brokenObserver = new RecordingObserver() {
      @Override
      public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                                  double nextBidAmount, double maxAmount, boolean isLeader) {
        throw new RuntimeException("observer crashed");
      }
    };
    auctionService.addObserver(brokenObserver);

    AutoBidManager.getInstance().addAutoBids(new AutoBid(ID1, 200L, 2000.0));
    AutoBidManager.getInstance().addAutoBids(new AutoBid(ID1, 300L, 2500.0));

    assertDoesNotThrow(() -> auctionService.placeBid(ID1, 99L, 1200.0));
  }

  @Test
  void testConstructorNullRepositoryAndNullItemService() {
    AuctionServiceImpl service = new AuctionServiceImpl(null, null);
    assertNotNull(service);
  }

  @Test
  void testDeleteAuctionThrowsValidationExceptionWhenRoleNotSellerOrAdmin() {
    assertThrows(ValidationException.class, () -> auctionService.deleteAuction(ID1, 10L, "BUYER"));
  }

  @Test
  void testCancelAuctionThrowsValidationExceptionWhenFinished() {
    assertThrows(ValidationException.class, () -> auctionService.cancelAuction(ID, 1L, "ADMIN"));
  }

  @Test
  void testCancelAuctionsBySellerSuccess() {
    Auction auction = auctionService.getAuctionById(ID1);
    assertEquals(AuctionStatus.RUNNING, auction.getStatus());

    assertDoesNotThrow(() -> auctionService.cancelAuctionsBySeller(10L));

    Auction canceled = auctionService.getAuctionById(ID1);
    assertEquals(AuctionStatus.CANCELED, canceled.getStatus());
  }

  @Test
  void testTriggerAutoBidsWithNonExistentAuctionIdNoOp() {
    assertDoesNotThrow(() -> auctionService.triggerAutoBids(9999L));
  }

  @Test
  void testTriggerAutoBidsWithNonRunningAuctionIdNoOp() {
    assertDoesNotThrow(() -> auctionService.triggerAutoBids(ID));
  }
}
