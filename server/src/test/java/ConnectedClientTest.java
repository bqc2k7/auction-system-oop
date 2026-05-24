import com.auction.model.Auction;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.User;
import com.auction.model.Admin;
import com.auction.model.Art;
import com.auction.model.AutoBid;
import com.auction.model.Bid;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.network.dto.BanUserRequest;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.CancelAuctionRequest;
import com.auction.network.dto.CreateAuctionRequest;
import com.auction.network.dto.CreateItemRequest;
import com.auction.network.dto.CreateItemResponse;
import com.auction.network.dto.DeleteAuctionRequest;
import com.auction.network.dto.DeleteItemRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetAuctionsRequest;
import com.auction.network.dto.GetAuctionsResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.GetUsersRequest;
import com.auction.network.dto.GetUsersResponse;
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.LoginResponse;
import com.auction.network.dto.NotificationResponse;
import com.auction.network.dto.PlaceBidRequest;
import com.auction.network.dto.RegisterRequest;
import com.auction.network.dto.SetAutoBidRequest;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.UpdateAuctionRequest;
import com.auction.network.dto.UpdateItemRequest;
import com.auction.network.dto.WatchAuctionRequest;
import com.auction.server.manager.AutoBidManager;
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
  void testRegisterSellerReturnsSuccessResponse() throws Exception {
    FakeUserService userService = new FakeUserService();
    Harness harness = newHarness(new FakeAuctionService(), userService, new FakeItemService());

    harness.clientOut.writeObject(new RegisterRequest("newSeller", "secret", "s@x.com", "HN", "seller"));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, response);
    assertNotNull(userService.registeredUser);
    assertEquals("SELLER", userService.registeredUser.getRole());
    assertEquals("newSeller", userService.registeredUser.getUsername());
  }

  @Test
  void testRegisterWithInvalidRoleReturnsValidationErrorResponse() throws Exception {
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new RegisterRequest("newUser", "secret", "u@x.com", "HN", "manager"));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(ErrorResponse.class, response);
    assertTrue(((ErrorResponse) response).message().contains("Invalid role specified"));
  }

  @Test
  void testRegisterWithNullRoleReturnsValidationErrorResponse() throws Exception {
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new RegisterRequest("newUser", "secret", "u@x.com", "HN", null));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(ErrorResponse.class, response);
    assertTrue(((ErrorResponse) response).message().contains("Role cannot be null"));
  }

  @Test
  void testSellerCanCreateItemAndReceiveCreatedItemResponse() throws Exception {
    FakeItemService itemService = new FakeItemService();
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), itemService);

    harness.clientOut.writeObject(new LoginRequest("seller", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new CreateItemRequest("ART", "Painting", "Oil", 1200.0));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(CreateItemResponse.class, response);
    CreateItemResponse created = (CreateItemResponse) response;
    assertEquals("Painting", created.item().getName());
    assertEquals(10L, itemService.lastAddItemOwnerId);
  }

  @Test
  void testGetAuctionsReturnsHighestBidderNameAndCurrentAmount() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    FakeUserService userService = new FakeUserService();
    Auction auction = new Auction(501L, 10L, 1000.0,
        LocalDateTime.now().minusHours(1),
        LocalDateTime.now().plusHours(3),
        com.auction.model.AuctionStatus.RUNNING);
    auction.addBid(new Bid(9001L, 501L, 1L, 1500.0, LocalDateTime.now()));
    auctionService.auctions = List.of(auction);
    userService.setBanned(1L, false);

    Harness harness = newHarness(auctionService, userService, new FakeItemService());

    harness.clientOut.writeObject(new GetAuctionsRequest());
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(GetAuctionsResponse.class, response);
    GetAuctionsResponse auctionsResponse = (GetAuctionsResponse) response;
    List<?> summaries = List.copyOf(auctionsResponse.auctions());
    assertEquals(1, summaries.size());
    Object first = summaries.get(0);
    assertInstanceOf(com.auction.network.dto.AuctionSummary.class, first);
    com.auction.network.dto.AuctionSummary summary = (com.auction.network.dto.AuctionSummary) first;
    assertEquals(1L, summary.highestBidderId());
    assertEquals("bidder", summary.highestBidderName());
    assertEquals(1500.0, summary.currentAmount(), 0.001);
    assertEquals("bidder", summary.bidderNamesById().get(1L));
  }

  @Test
  void testAdminBanSellerCancelsSellerAuctionsAndNotifiesSeller() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    FakeUserService userService = new FakeUserService();
    Harness adminHarness = newHarness(auctionService, userService, new FakeItemService());
    Harness sellerHarness = newHarness(auctionService, userService, new FakeItemService());

    adminHarness.clientOut.writeObject(new LoginRequest("admin", "secret"));
    adminHarness.clientOut.flush();
    Object adminLoginResponse = adminHarness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, adminLoginResponse);

    sellerHarness.clientOut.writeObject(new LoginRequest("seller", "secret"));
    sellerHarness.clientOut.flush();
    Object sellerLoginResponse = sellerHarness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, sellerLoginResponse);

    adminHarness.clientOut.writeObject(new BanUserRequest(10L, true));
    adminHarness.clientOut.flush();

    Object sellerNotification = sellerHarness.clientIn.readObject();
    assertInstanceOf(NotificationResponse.class, sellerNotification);
    NotificationResponse notification = (NotificationResponse) sellerNotification;
    assertTrue(notification.forceLogout());

    Object adminResponse = adminHarness.clientIn.readObject();
    assertInstanceOf(SuccessResponse.class, adminResponse);
    assertEquals(10L, auctionService.lastCancelAuctionsBySellerId);
    assertEquals(1, userService.releaseSessionCallCount);
    assertEquals(10L, userService.lastReleasedSessionUserId);
  }

  @Test
  void testAdminBanBidderRemovesBidderBidsAndUnbanDoesNotTriggerCleanup() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    FakeUserService userService = new FakeUserService();
    Harness harness = newHarness(auctionService, userService, new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("admin", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new BanUserRequest(1L, true));
    harness.clientOut.flush();
    Object banResponse = harness.clientIn.readObject();
    assertInstanceOf(SuccessResponse.class, banResponse);
    assertEquals(1L, auctionService.lastRemoveBidsByBidderId);

    harness.clientOut.writeObject(new BanUserRequest(1L, false));
    harness.clientOut.flush();
    Object unbanResponse = harness.clientIn.readObject();
    assertInstanceOf(SuccessResponse.class, unbanResponse);
    assertEquals(1L, auctionService.lastRemoveBidsByBidderId);
    assertEquals(null, auctionService.lastCancelAuctionsBySellerId);
  }

  @Test
  void testAdminCanUpdateAuctionAndReceiveSuccessResponse() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("admin", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    LocalDateTime start = LocalDateTime.now().plusHours(1);
    LocalDateTime end = start.plusHours(2);
    harness.clientOut.writeObject(new UpdateAuctionRequest(321L, start, end, 75.0));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, response);
    assertEquals(321L, auctionService.lastUpdatedAuctionId);
    assertEquals(99L, auctionService.lastUpdateActorUserId);
    assertEquals("ADMIN", auctionService.lastUpdateActorRole);
    assertEquals(75.0, auctionService.lastUpdatedMinStep, 0.001);
  }

  @Test
  void testAdminCanCancelAuctionAndReceiveSuccessResponse() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("admin", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new CancelAuctionRequest(654L));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, response);
    assertEquals(654L, auctionService.lastCanceledAuctionId);
    assertEquals(99L, auctionService.lastCancelActorUserId);
    assertEquals("ADMIN", auctionService.lastCancelActorRole);
  }

  @Test
  void testSellerCanDeleteAuctionAndReceiveSuccessResponse() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("seller", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new DeleteAuctionRequest(987L));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, response);
    assertEquals(987L, auctionService.lastDeletedAuctionId);
    assertEquals(10L, auctionService.lastDeleteActorUserId);
    assertEquals("SELLER", auctionService.lastDeleteActorRole);
  }

  @Test
  void testAdminGetUsersReturnsUserSummaries() throws Exception {
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("admin", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new GetUsersRequest());
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(GetUsersResponse.class, response);
    GetUsersResponse usersResponse = (GetUsersResponse) response;
    assertEquals(3, usersResponse.users().size());
    assertEquals("BIDDER", usersResponse.users().get(0).role());
    assertEquals("seller", usersResponse.users().get(1).username());
    assertEquals("ADMIN", usersResponse.users().get(2).role());
  }

  @Test
  void testBidderCanPlaceBidThroughRequestFlow() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("bidder", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new PlaceBidRequest(321L, 1750.0));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, response);
    assertEquals(321L, auctionService.lastPlacedBidAuctionId);
    assertEquals(1L, auctionService.lastPlacedBidUserId);
    assertEquals(1750.0, auctionService.lastPlacedBidPrice, 0.001);
  }

  @Test
  void testSetAutoBidWithZeroAmountRemovesExistingAutoBid() throws Exception {
    FakeAuctionService auctionService = new FakeAuctionService();
    Harness harness = newHarness(auctionService, new FakeUserService(), new FakeItemService());
    AutoBidManager.getInstance().reset();
    AutoBidManager.getInstance().addAutoBids(new AutoBid(1L, 222L, 2500.0));

    harness.clientOut.writeObject(new LoginRequest("bidder", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.clientOut.writeObject(new SetAutoBidRequest(222L, 0.0));
    harness.clientOut.flush();
    Object response = harness.clientIn.readObject();

    assertInstanceOf(SuccessResponse.class, response);
    assertEquals(0, AutoBidManager.getInstance().getAutoBidsForAuction(222L).size());
    assertEquals(null, auctionService.lastTriggeredAutoBidAuctionId);
  }

  @Test
  void testAuthenticatedMatchingUserReceivesAutoBidOutbidNotification() throws Exception {
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), new FakeItemService());

    harness.clientOut.writeObject(new LoginRequest("bidder", "secret"));
    harness.clientOut.flush();
    Object loginResponse = harness.clientIn.readObject();
    assertInstanceOf(LoginResponse.class, loginResponse);

    harness.connectedClient.onAutoBidOutbid(700L, 1L, 1900.0, 2000.0, 2500.0, false);
    Object response = harness.clientIn.readObject();

    assertInstanceOf(AutoBidOutbidResponse.class, response);
    AutoBidOutbidResponse outbidResponse = (AutoBidOutbidResponse) response;
    assertEquals(700L, outbidResponse.getAuctionId());
    assertEquals(1900.0, outbidResponse.getCurrentPrice(), 0.001);
    assertEquals(2000.0, outbidResponse.getNextBidAmount(), 0.001);
    assertEquals(2500.0, outbidResponse.getMaxAmount(), 0.001);
    assertTrue(!outbidResponse.isLeader());
  }

  @Test
  void testAuctionUpdatedSendsAuctionUpdateResponse() throws Exception {
    Harness harness = newHarness(new FakeAuctionService(), new FakeUserService(), new FakeItemService());

    harness.connectedClient.onAuctionUpdated(888L, "CANCELLED");
    Object response = harness.clientIn.readObject();

    assertInstanceOf(AuctionUpdateResponse.class, response);
    AuctionUpdateResponse updateResponse = (AuctionUpdateResponse) response;
    assertEquals(888L, updateResponse.auctionId());
    assertEquals("CANCELLED", updateResponse.eventType());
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
    private Collection<Auction> auctions = List.of();
    private Long lastCancelAuctionsBySellerId;
    private Long lastRemoveBidsByBidderId;
    private Long lastUpdatedAuctionId;
    private Long lastUpdateActorUserId;
    private String lastUpdateActorRole;
    private double lastUpdatedMinStep;
    private Long lastCanceledAuctionId;
    private Long lastCancelActorUserId;
    private String lastCancelActorRole;
    private Long lastDeletedAuctionId;
    private Long lastDeleteActorUserId;
    private String lastDeleteActorRole;
    private Long lastPlacedBidAuctionId;
    private Long lastPlacedBidUserId;
    private double lastPlacedBidPrice;
    private Long lastTriggeredAutoBidAuctionId;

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
      lastPlacedBidAuctionId = auctionId;
      lastPlacedBidUserId = userId;
      lastPlacedBidPrice = bidPrice;
    }

    @Override
    public void closeAuction(Long auctionId) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Collection<Auction> getAllAuctions() {
      return auctions;
    }

    @Override
    public void triggerAutoBids(Long auctionId) {
      lastTriggeredAutoBidAuctionId = auctionId;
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
      lastUpdatedAuctionId = id;
      lastUpdatedMinStep = minStep;
      lastUpdateActorUserId = userId;
      lastUpdateActorRole = role;
    }

    @Override
    public void deleteAuction(Long id, Long userId, String role) {
      lastDeletedAuctionId = id;
      lastDeleteActorUserId = userId;
      lastDeleteActorRole = role;
    }

    @Override
    public void cancelAuction(Long id, Long userId, String role) {
      lastCanceledAuctionId = id;
      lastCancelActorUserId = userId;
      lastCancelActorRole = role;
    }

    @Override
    public void cancelAuctionsBySeller(Long sellerId) {
      lastCancelAuctionsBySellerId = sellerId;
    }

    @Override
    public void removeBidsByBidder(Long bidderId) {
      lastRemoveBidsByBidderId = bidderId;
    }

    @Override
    public void payAuction(Long auctionId, Long bidderId) {
      throw new UnsupportedOperationException();
    }
  }

  private static class FakeUserService implements UserService {
    private User user = new Bidder(1L, "bidder", "secret", "b@x.com", "HN");
    private User registeredUser;
    private final List<User> users = new ArrayList<>(List.of(
        user,
        new com.auction.model.Seller(10L, "seller", "secret", "s@x.com", "HN"),
        new Admin(99L, "admin", "secret", "a@x.com", "HN")
    ));
    private int releaseSessionCallCount;
    private Long lastReleasedSessionUserId;

    @Override
    public void register(User user) {
      this.user = user;
      this.registeredUser = user;
      this.users.add(user);
    }

    @Override
    public User login(String username, String password) {
      if ("admin".equals(username)) {
        return users.stream().filter(u -> "admin".equals(u.getUsername())).findFirst().orElse(user);
      }
      if ("seller".equals(username)) {
        return users.stream().filter(u -> "seller".equals(u.getUsername())).findFirst().orElse(user);
      }
      return users.stream().filter(u -> username.equals(u.getUsername())).findFirst().orElse(user);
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
      return users;
    }

    @Override
    public void setBanned(Long userId, boolean banned) {
      users.stream()
          .filter(u -> u.getId().equals(userId))
          .findFirst()
          .ifPresent(u -> u.setBanned(banned));
    }
  }

  private static class FakeItemService implements ItemService {
    private List<Item> items = List.of();
    private RuntimeException updateItemForOwnerError;
    private RuntimeException deleteItemForOwnerError;
    private Long lastAddItemOwnerId;

    @Override
    public Item addItem(String type, String name, String description, double startingPrice, Long ownerId) {
      lastAddItemOwnerId = ownerId;
      return new Art(777L, name, description, startingPrice, ownerId);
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
