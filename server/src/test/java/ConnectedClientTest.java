import com.auction.model.Auction;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.User;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.CreateAuctionRequest;
import com.auction.network.dto.DeleteItemRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.LoginResponse;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.UpdateItemRequest;
import com.auction.network.dto.WatchAuctionRequest;
import com.auction.server.service.AuctionObserver;
import com.auction.server.service.AuctionService;
import com.auction.server.service.ItemService;
import com.auction.server.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectedClientTest {

  private final List<AutoCloseable> closeables = new ArrayList<>();

  @AfterEach
  void tearDown() throws Exception {
    for (AutoCloseable closeable : closeables) {
      closeable.close();
    }
    closeables.clear();
  }

  @Test
  void testLoginThenGetItemsReturnsExpectedResponses() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    FakeUserService userService = new FakeUserService();
    FakeItemService itemService = new FakeItemService();
    itemService.items = List.of(new Electronics(10L, "Laptop", "Gaming", 1000, 1L));

    Harness harness = newHarness(auctionService, userService, itemService);

    harness.clientOut.writeObject(new LoginRequest("bidder", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();

    assertInstanceOf(LoginResponse.class, loginResponse);
    LoginResponse typedLogin = (LoginResponse) loginResponse;
    assertEquals("bidder", typedLogin.user().getUsername());

    harness.clientOut.writeObject(new GetItemsRequest());
    harness.clientOut.flush();
    Object itemsResponse = harness.clientIn.readObject();

    assertInstanceOf(GetItemsResponse.class, itemsResponse);
    GetItemsResponse typedItems = (GetItemsResponse) itemsResponse;
    assertEquals(1, typedItems.items().size());
  }

  @Test
  void testGetItemsWithoutAuthenticationReturnsErrorResponse() throws Exception {
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new GetItemsRequest());
    harness.clientOut.flush();

    Object response = harness.clientIn.readObject();
    assertInstanceOf(ErrorResponse.class, response);
    ErrorResponse error = (ErrorResponse) response;
    assertTrue(error.message().contains("Authentication required"));
  }

  @Test
  void testWatchAuctionThenOnBidPlacedSendsBidUpdate() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new WatchAuctionRequest(77L));
    harness.clientOut.flush();
    Object watchResponse = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, watchResponse);

    harness.connectedClient.onBidPlaced(77L, 5L, 1500.0);
    Object updateResponse = harness.clientIn.readObject();

    assertInstanceOf(BidUpdateResponse.class, updateResponse);
    BidUpdateResponse bidUpdate = (BidUpdateResponse) updateResponse;
    assertEquals(77L, bidUpdate.getAuctionId());
    assertEquals(5L, bidUpdate.getBidderId());
    assertEquals(1500.0, bidUpdate.getNewPrice(), 0.001);

    assertNotNull(auctionService.observer);
  }

  @Test
  void testOnBidPlacedSendsBidUpdateEvenWhenClientIsWatchingDifferentAuction() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new WatchAuctionRequest(88L));
    harness.clientOut.flush();
    Object watchResponse = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, watchResponse);

    harness.connectedClient.onBidPlaced(77L, 5L, 1500.0);
    Object updateResponse = harness.clientIn.readObject();

    assertInstanceOf(BidUpdateResponse.class, updateResponse);
    BidUpdateResponse bidUpdate = (BidUpdateResponse) updateResponse;
    assertEquals(77L, bidUpdate.getAuctionId());
    assertEquals(5L, bidUpdate.getBidderId());
    assertEquals(1500.0, bidUpdate.getNewPrice(), 0.001);
  }

  @Test
  void testOnBidPlacedSendsBidUpdateWithoutWatchAuctionRequest() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.connectedClient.onBidPlaced(99L, 7L, 2000.0);
    Object updateResponse = harness.clientIn.readObject();

    assertInstanceOf(BidUpdateResponse.class, updateResponse);
    BidUpdateResponse bidUpdate = (BidUpdateResponse) updateResponse;
    assertEquals(99L, bidUpdate.getAuctionId());
    assertEquals(7L, bidUpdate.getBidderId());
    assertEquals(2000.0, bidUpdate.getNewPrice(), 0.001);
  }

  @Test
  void testOnBidPlacedSendsGlobalUpdatesAfterWatchSwitch() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new WatchAuctionRequest(77L));
    harness.clientOut.flush();
    Object firstWatchResponse = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, firstWatchResponse);

    harness.clientOut.writeObject(new WatchAuctionRequest(88L));
    harness.clientOut.flush();
    Object secondWatchResponse = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, secondWatchResponse);

    harness.connectedClient.onBidPlaced(77L, 5L, 1500.0);
    Object firstUpdateResponse = harness.clientIn.readObject();

    assertInstanceOf(BidUpdateResponse.class, firstUpdateResponse);
    BidUpdateResponse firstBidUpdate = (BidUpdateResponse) firstUpdateResponse;
    assertEquals(77L, firstBidUpdate.getAuctionId());
    assertEquals(5L, firstBidUpdate.getBidderId());
    assertEquals(1500.0, firstBidUpdate.getNewPrice(), 0.001);

    harness.connectedClient.onBidPlaced(88L, 6L, 1600.0);
    Object secondUpdateResponse = harness.clientIn.readObject();

    assertInstanceOf(BidUpdateResponse.class, secondUpdateResponse);
    BidUpdateResponse secondBidUpdate = (BidUpdateResponse) secondUpdateResponse;
    assertEquals(88L, secondBidUpdate.getAuctionId());
    assertEquals(6L, secondBidUpdate.getBidderId());
    assertEquals(1600.0, secondBidUpdate.getNewPrice(), 0.001);
  }

  @Test
  void testSellerCannotUpdateItemOwnedByOtherSellerThroughRequestFlow() throws Exception {
    FakeItemService itemService = new FakeItemService();
    itemService.updateItemForOwnerError = new RuntimeException("Validation Error: Seller can only update own items");
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), itemService);

    harness.clientOut.writeObject(new LoginRequest("seller", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new UpdateItemRequest(999L, "ART", "x", "y", 1000.0));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(ErrorResponse.class, response);
    assertTrue(((ErrorResponse) response).message().contains("Seller can only update own items"));
  }

  @Test
  void testSellerCannotDeleteItemOwnedByOtherSellerThroughRequestFlow() throws Exception {
    FakeItemService itemService = new FakeItemService();
    itemService.deleteItemForOwnerError = new RuntimeException("Validation Error: Seller can only delete own items");
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), itemService);

    harness.clientOut.writeObject(new LoginRequest("seller", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new DeleteItemRequest(999L));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(ErrorResponse.class, response);
    assertTrue(((ErrorResponse) response).message().contains("Seller can only delete own items"));
  }

  @Test
  void testSellerCannotCreateAuctionFromOtherSellerItemThroughRequestFlow() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    auctionService.createAuctionError = new RuntimeException(
        "Validation Error: Seller can only create auction for own item");
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("seller", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    LocalDateTime start = LocalDateTime.now().plusHours(2);
    LocalDateTime end = start.plusHours(2);
    harness.clientOut.writeObject(new CreateAuctionRequest(999L, start, end, 50.0));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(ErrorResponse.class, response);
    assertTrue(((ErrorResponse) response).message().contains("Seller can only create auction for own item"));
  }

  @Test
  void testCloseReleasesCurrentUserSessionExactlyOnce() throws Exception {
    FakeUserService userService = new FakeUserService();
    Harness harness = newHarness(new FakeAuctionService(), userService, new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("bidder", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.connectedClient.close();
    harness.connectedClient.close();

    assertEquals(1, userService.releaseSessionCallCount);
    assertEquals(1L, userService.lastReleasedSessionUserId);
  }

  private Harness newHarness(FakeAuctionService auctionService,
                             FakeUserService userService,
                             FakeItemService itemService) throws Exception {
    ServerSocket serverSocket = new ServerSocket(0);
    closeables.add(serverSocket);

    Socket clientSocket = new Socket("127.0.0.1", serverSocket.getLocalPort());
    closeables.add(clientSocket);

    Socket serverSideSocket = serverSocket.accept();
    closeables.add(serverSideSocket);

    ObjectOutputStream clientOut = new ObjectOutputStream(clientSocket.getOutputStream());
    clientOut.flush();

    ConnectedClient connectedClient = new ConnectedClient(
        serverSideSocket,
        1,
        auctionService,
        userService,
        itemService
    );
    ObjectInputStream clientIn = new ObjectInputStream(clientSocket.getInputStream());

    Thread thread = new Thread(connectedClient::readMessages);
    thread.start();

    closeables.add(() -> {
      connectedClient.close();
      thread.join(3000);
    });

    return new Harness(connectedClient, clientOut, clientIn);
  }

  private record Harness(ConnectedClient connectedClient,
                         ObjectOutputStream clientOut,
                         ObjectInputStream clientIn) {
  }

  private static class FakeAuctionService implements AuctionService {
    private AuctionObserver observer;
    private RuntimeException createAuctionError;

    @Override
    public Auction createAuction(Long itemId, LocalDateTime startTime, LocalDateTime endTime,
                                 double minStep, Long creatorUserId, String creatorRole) {
      if (createAuctionError != null) {
        throw createAuctionError;
      }
      return new Auction(999L, itemId, startTime, endTime, com.auction.model.AuctionStatus.OPEN);
    }

    @Override
    public void placeBid(Long auctionId, Long userId, double bidPrice) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void closeAuction(Long auctionId) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Collection<Auction> getAllAuctions() {
      return List.of();
    }

    @Override
    public void triggerAutoBids(Long auctionId) {
      // not used in these tests
    }

    @Override
    public void addObserver(AuctionObserver observer) {
      this.observer = observer;
    }

    @Override
    public void removeObserver(AuctionObserver observer) {
      if (this.observer == observer) {
        this.observer = null;
      }
    }

    @Override
    public void notifyAuctionUpdated(Long auctionId, String eventType) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Auction getAuctionById(Long id) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void updateAuction(Long id, LocalDateTime start, LocalDateTime end) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void updateAuction(Long id, LocalDateTime start, LocalDateTime end,
                              double minStep, Long userId, String role) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void deleteAuction(Long id, Long userId, String role) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void cancelAuction(Long id, Long userId, String role) {

    }

    @Override
    public void cancelAuctionsBySeller(Long sellerId) {

    }

    @Override
    public void removeBidsByBidder(Long bidderId) {

    }

    @Override
    public void payAuction(Long auctionId, Long bidderId) {
      throw new UnsupportedOperationException();
    }
  }

  private static class FakeUserService implements UserService {
    private User user = new Bidder(1L, "bidder", "secret", "b@x.com", "HN");
    private int releaseSessionCallCount;
    private Long lastReleasedSessionUserId;

    @Override
    public void register(User user) {
      this.user = user;
    }

    @Override
    public User login(String username, String password) {
      if ("seller".equals(username)) {
        return new com.auction.model.Seller(10L, "seller", "secret", "s@x.com", "HN");
      }
      return user;
    }

    @Override
    public void releaseSession(Long userId) {
      releaseSessionCallCount++;
      lastReleasedSessionUserId = userId;
    }

    @Override
    public void deleteUser(Long id) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void updateUser(Long id, String name, String password, String email, String address) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Collection<User> getAllUsers() {
      return List.of(user);
    }

    @Override
    public void setBanned(Long userId, boolean banned) {

    }
  }

  private static class FakeItemService implements ItemService {
    private List<Item> items = List.of();
    private RuntimeException updateItemForOwnerError;
    private RuntimeException deleteItemForOwnerError;

    @Override
    public Item addItem(String type, String name, String description, double startingPrice, Long ownerId) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Item> getItemById(Long id) {
      return Optional.empty();
    }

    @Override
    public List<Item> getAllItems() {
      return items;
    }

    @Override
    public List<Item> getItemsByOwnerId(Long ownerId) {
      return List.of();
    }

    @Override
    public void deleteItem(Long id) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void updateItem(Long id, Item updatedItem) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void updateItemForOwner(Long id, Item updatedItem, Long ownerId) {
      if (updateItemForOwnerError != null) {
        throw updateItemForOwnerError;
      }
    }

    @Override
    public void deleteItemForOwner(Long id, Long ownerId) {
      if (deleteItemForOwnerError != null) {
        throw deleteItemForOwnerError;
      }
    }
  }
}
