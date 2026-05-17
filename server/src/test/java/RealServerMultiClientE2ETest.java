import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.User;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.LoginResponse;
import com.auction.network.dto.PlaceBidRequest;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.WatchAuctionRequest;
import com.auction.server.manager.AuctionManager;
import com.auction.server.repository.AuctionRepository;
import com.auction.server.repository.ItemRepository;
import com.auction.server.repository.UserRepository;
import com.auction.server.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RealServerMultiClientE2ETest {
  private static final Long AUCTION_ID = 2L;
  private static final Long ITEM_ID = 101L;
  private static final double INITIAL_PRICE = 1000.0;

  private FakeAuctionRepository auctionRepository;
  private AuctionServer server;
  private Thread serverThread;
  private final List<TestClient> clients = new ArrayList<>();

  @BeforeEach
  void setUp() throws Exception {
    AuctionManager.getInstance().reset();
    auctionRepository = new FakeAuctionRepository();
    auctionRepository.seed(runningAuction());

    server = new AuctionServer(0, auctionRepository, new FakeItemRepository(), new FakeUserRepository());
    serverThread = new Thread(server::start);
    serverThread.start();
    waitForServerToStart();
  }

  @AfterEach
  void tearDown() throws Exception {
    for (TestClient client : clients) {
      client.close();
    }
    if (server != null) {
      server.stop();
    }
    if (serverThread != null) {
      serverThread.join(3000);
    }
    AuctionManager.getInstance().reset();
  }

  @Test
  void shouldBroadcastBidUpdatesToAllConnectedClients() throws Exception {
    TestClient firstClient = connectAndWatch("bidder101", "secret101");
    TestClient secondClient = connectAndWatch("bidder102", "secret102");
    TestClient thirdClient = connectAndWatch("bidder103", "secret103");

    firstClient.placeBid(1100.0);
    secondClient.placeBid(1200.0);
    thirdClient.placeBid(1300.0);

    assertBidUpdates(firstClient, 1100.0, 1200.0, 1300.0);
    assertBidUpdates(secondClient, 1100.0, 1200.0, 1300.0);
    assertBidUpdates(thirdClient, 1100.0, 1200.0, 1300.0);

    Auction persistedAuction = auctionRepository.load().get(AUCTION_ID);
    assertEquals(1300.0, persistedAuction.getHighestBid().getAmount(), 0.001);
    assertEquals(103L, persistedAuction.getHighestBid().getBidderId());
  }

  @Test
  void shouldBroadcastBidUpdatesToConnectedClientsRegardlessOfWatchState() throws Exception {
    TestClient watchingTargetAuction = connectAndWatch("bidder101", "secret101");
    TestClient watchingDifferentAuction = connectAndWatchAuction("bidder102", "secret102", 999L);
    TestClient noWatchClient = connectWithoutWatch("bidder103", "secret103");

    watchingTargetAuction.placeBid(1100.0);

    BidUpdateResponse updateForTargetWatcher = watchingTargetAuction.takeUpdate();
    assertEquals(AUCTION_ID, updateForTargetWatcher.getAuctionId());
    assertEquals(1100.0, updateForTargetWatcher.getNewPrice(), 0.001);

    BidUpdateResponse updateForDifferentWatcher = watchingDifferentAuction.takeUpdate();
    assertEquals(AUCTION_ID, updateForDifferentWatcher.getAuctionId());
    assertEquals(1100.0, updateForDifferentWatcher.getNewPrice(), 0.001);

    BidUpdateResponse updateForNoWatchClient = noWatchClient.takeUpdate();
    assertEquals(AUCTION_ID, updateForNoWatchClient.getAuctionId());
    assertEquals(1100.0, updateForNoWatchClient.getNewPrice(), 0.001);
  }

  @Test
  void shouldRejectSecondSocketLoginForSameAccount() throws Exception {
    connectWithoutWatch("bidder101", "secret101");
    TestClient secondClient = connectRaw();

    Object secondLoginResponse = secondClient.request(new LoginRequest("bidder101", "secret101"));

    ErrorResponse errorResponse = assertInstanceOf(ErrorResponse.class, secondLoginResponse);
    assertNotNull(errorResponse.message());
    assertTrue(errorResponse.message().toLowerCase().contains("đăng nhập")
        || errorResponse.message().toLowerCase().contains("phiên")
        || errorResponse.message().toLowerCase().contains("session"));
  }

  @Test
  void shouldAllowLoginAgainAfterFirstSocketDisconnects() throws Exception {
    TestClient firstClient = connectWithoutWatch("bidder101", "secret101");
    firstClient.close();

    TestClient secondClient = connectRaw();
    Object reloginResponse = secondClient.request(new LoginRequest("bidder101", "secret101"));

    assertInstanceOf(LoginResponse.class, reloginResponse);
  }

  private TestClient connectAndWatch(String username, String password) throws Exception {
    return connectAndWatchAuction(username, password, AUCTION_ID);
  }

  private TestClient connectAndWatchAuction(String username, String password, Long auctionIdToWatch) throws Exception {
    TestClient client = connectAndLogin(username, password);
    Object watchResponse = client.request(new WatchAuctionRequest(auctionIdToWatch));
    assertInstanceOf(SuccessResponse.class, watchResponse);
    return client;
  }

  private TestClient connectWithoutWatch(String username, String password) throws Exception {
    return connectAndLogin(username, password);
  }

  private TestClient connectAndLogin(String username, String password) throws Exception {
    TestClient client = connectRaw();
    Object loginResponse = client.request(new LoginRequest(username, password));
    assertInstanceOf(LoginResponse.class, loginResponse);
    return client;
  }

  private TestClient connectRaw() throws Exception {
    TestClient client = new TestClient(server.getLocalPort());
    clients.add(client);
    return client;
  }

  private void assertBidUpdates(TestClient client, double... expectedPrices) throws Exception {
    for (double expectedPrice : expectedPrices) {
      BidUpdateResponse update = client.takeUpdate();
      assertEquals(AUCTION_ID, update.getAuctionId());
      assertEquals(expectedPrice, update.getNewPrice(), 0.001);
    }
  }

  private Auction runningAuction() {
    Auction auction = new Auction(
        AUCTION_ID,
        ITEM_ID,
        INITIAL_PRICE,
        1.0,
        LocalDateTime.now().minusHours(1),
        LocalDateTime.now().plusHours(1),
        AuctionStatus.RUNNING
    );
    auction.addBid(new Bid(10L, AUCTION_ID, 100L, INITIAL_PRICE, LocalDateTime.now()));
    return auction;
  }

  private void waitForServerToStart() throws Exception {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
    while (server.getLocalPort() == 0 && System.nanoTime() < deadline) {
      Thread.onSpinWait();
    }
    assertTrue(server.getLocalPort() > 0, "Server phải bind port trước khi client kết nối");
  }

  private static class TestClient implements AutoCloseable {
    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;
    private final BlockingQueue<Object> responses = new LinkedBlockingQueue<>();
    private final BlockingQueue<BidUpdateResponse> updates = new LinkedBlockingQueue<>();
    private final Thread listenerThread;
    private final CountDownLatch closed = new CountDownLatch(1);

    TestClient(int port) throws Exception {
      socket = new Socket("127.0.0.1", port);
      out = new ObjectOutputStream(socket.getOutputStream());
      out.flush();
      in = new ObjectInputStream(socket.getInputStream());
      listenerThread = new Thread(this::listen);
      listenerThread.start();
    }

    Object request(Object request) throws Exception {
      synchronized (out) {
        out.writeObject(request);
        out.flush();
      }
      Object response = responses.poll(3, TimeUnit.SECONDS);
      assertTrue(response != null, "Client phải nhận response cho " + request.getClass().getSimpleName());
      return response;
    }

    void placeBid(double price) throws Exception {
      Object response = request(new PlaceBidRequest(AUCTION_ID, price));
      assertInstanceOf(SuccessResponse.class, response);
    }

    BidUpdateResponse takeUpdate() throws Exception {
      BidUpdateResponse update = updates.poll(3, TimeUnit.SECONDS);
      assertTrue(update != null, "Client phải nhận BidUpdateResponse");
      return update;
    }

    private void listen() {
      try {
        while (!socket.isClosed()) {
          Object message = in.readObject();
          if (message instanceof BidUpdateResponse update) {
            updates.add(update);
          } else {
            responses.add(message);
          }
        }
      } catch (Exception ignored) {
      } finally {
        closed.countDown();
      }
    }

    @Override
    public void close() throws Exception {
      socket.close();
      closed.await(3, TimeUnit.SECONDS);
      listenerThread.join(3000);
    }
  }

  private static class FakeAuctionRepository implements AuctionRepository {
    private final Map<Long, Auction> store = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public Map<Long, Auction> load() {
      return new java.util.HashMap<>(store);
    }

    @Override
    public void save(Collection<Auction> auctions) {
      store.clear();
      for (Auction auction : auctions) {
        store.put(auction.getId(), new Auction(auction));
      }
    }

    void seed(Auction auction) {
      store.put(auction.getId(), new Auction(auction));
    }
  }

  private static class FakeItemRepository implements ItemRepository {
    @Override
    public Map<Long, Item> load() {
      return Map.of(ITEM_ID, new Electronics(ITEM_ID, "item-101", "desc", INITIAL_PRICE, 10L));
    }

    @Override
    public void save(Collection<Item> items) {
    }
  }

  private static class FakeUserRepository implements UserRepository {
    @Override
    public Map<Long, User> load() {
      return Map.of(
          101L, new Bidder(101L, "bidder101", PasswordUtil.hashPassword("secret101"), "101@test.local", "HN"),
          102L, new Bidder(102L, "bidder102", PasswordUtil.hashPassword("secret102"), "102@test.local", "HN"),
          103L, new Bidder(103L, "bidder103", PasswordUtil.hashPassword("secret103"), "103@test.local", "HN")
      );
    }

    @Override
    public void save(Collection<User> users) {
    }
  }
}
