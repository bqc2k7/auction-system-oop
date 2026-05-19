import com.auction.model.Admin;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AutoBid;
import com.auction.model.Bidder;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.model.Vehicle;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.CancelAuctionRequest;
import com.auction.network.dto.CreateAuctionRequest;
import com.auction.network.dto.CreateAuctionResponse;
import com.auction.network.dto.CreateItemRequest;
import com.auction.network.dto.CreateItemResponse;
import com.auction.network.dto.DeleteAuctionRequest;
import com.auction.network.dto.DeleteItemRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.AuctionSummary;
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
import com.auction.network.dto.UserSummary;
import com.auction.network.dto.BanUserRequest;
import com.auction.network.dto.UpdateAuctionRequest;
import com.auction.network.dto.UpdateItemRequest;
import com.auction.network.dto.WatchAuctionRequest;
import com.auction.server.manager.AutoBidManager;
import com.auction.server.service.AuctionObserver;
import com.auction.server.service.AuctionService;
import com.auction.server.service.ItemService;
import com.auction.server.service.UserService;
import com.auction.exception.ValidationException;
import com.auction.server.validator.AuctionValidator;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ConnectedClient implements AuctionObserver {
    private final Socket clientSocket;
    private final ObjectInputStream in;
    private final ObjectOutputStream out;
    private final int clientId;
    private final AuctionService auctionService;
    private final UserService userService;
    private final ItemService itemService;

    private static final Map<Long, ConnectedClient> ACTIVE_CLIENTS = new java.util.concurrent.ConcurrentHashMap<>();

    private final Object writeLock = new Object();

    private volatile Long watchingAuctionId;
    private User currentUser;

    public ConnectedClient(Socket clientSocket, int clientId, AuctionService auctionService,
                           UserService userService, ItemService itemService) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;
        this.auctionService = auctionService;
        this.userService = userService;
        this.itemService = itemService;

        try {
            System.out.println("Client " + clientId + ": Client Connected");
            this.out = new ObjectOutputStream(clientSocket.getOutputStream());
            this.out.flush(); // Send stream header immediately to prevent deadlock
            this.in = new ObjectInputStream(new BufferedInputStream(clientSocket.getInputStream()));

            this.auctionService.addObserver(this);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void sendResponse(Object response) throws IOException {
        synchronized (writeLock) {
            out.writeObject(response);
            out.flush();
        }
    }

    private boolean isAuthenticated() {
        return currentUser != null;
    }

    private void requireRole(String role) {
        if (!isAuthenticated()) {
            throw new SecurityException("Authentication required");
        }
        if (currentUser.isBanned()) {
            throw new SecurityException("Tài khoản của bạn đã bị khóa.");
        }
        if (!role.equals(currentUser.getRole())) {
            throw new SecurityException("Unauthorized: Requires " + role + " role");
        }
    }

    private void requireAnyRole(String... roles) {
        if (!isAuthenticated()) {
            throw new SecurityException("Authentication required");
        }
        if (currentUser.isBanned()) {
            throw new SecurityException("Tài khoản của bạn đã bị khóa.");
        }
        String currentRole = currentUser.getRole();
        for (String role : roles) {
            if (role.equals(currentRole)) {
                return; // Authorized
            }
        }
        throw new SecurityException("Unauthorized: Insufficient permissions");
    }

    public void readMessages() {
        try {
            while (true) {
                Object obj = in.readObject();
                processRequest(obj);
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client #" + clientId + " disconnected");
        } catch (Exception e) {
            System.err.println("Error processing message from Client " + clientId + ": " + e.getMessage());
        } finally {
            close();
        }
    }

    private void processRequest(Object req) {
        if (req == null) {
            sendErrorResponse("Invalid request: null payload");
            return;
        }

        System.out.println("Client " + clientId + " sent: " + req.getClass().getSimpleName());

        try {
            if (req instanceof PlaceBidRequest request) {
                handlePlaceBid(request);
            } else if (req instanceof LoginRequest request) {
                handleLogin(request);
            } else if (req instanceof RegisterRequest request) {
                handleRegister(request);
            } else if (req instanceof CreateItemRequest request) {
                handleCreateItem(request);
            } else if (req instanceof CreateAuctionRequest request) {
                handleCreateAuction(request);
            } else if (req instanceof UpdateItemRequest request) {
                handleUpdateItem(request);
            } else if (req instanceof DeleteItemRequest request) {
                handleDeleteItem(request);
            } else if (req instanceof UpdateAuctionRequest request) {
                handleUpdateAuction(request);
            } else if (req instanceof DeleteAuctionRequest request) {
                handleDeleteAuction(request);
            } else if (req instanceof WatchAuctionRequest request) {
                handleWatchAuction(request);
            } else if (req instanceof GetAuctionsRequest request) {
                handleGetAuctions();
            } else if (req instanceof SetAutoBidRequest request) {
                handleSetAutoBid(request);
            } else if (req instanceof GetItemsRequest) {
                handleGetItems();
            } else if (req instanceof CancelAuctionRequest request) {
                handleCancelAuction(request);
            } else if (req instanceof GetUsersRequest) {
                handleGetUsers();
            } else if (req instanceof BanUserRequest request) {
                handleBanUser(request);
            } else {
                String message = "Unhandled request type: " + req.getClass().getSimpleName();
                System.out.println(message);
                sendErrorResponse(message);
            }
        } catch (ValidationException e) {
            String errorMsg = e.getMessage();
            sendErrorResponse("Validation Error: " + (errorMsg != null ? errorMsg : ""));
        } catch (Exception e) {
            String errorMsg = e.getMessage();
            sendErrorResponse(errorMsg != null ? errorMsg : "Unknown error occurred: " + e.getClass().getSimpleName());
        }
    }

    private void sendErrorResponse(String message) {
        try {
            sendResponse(new ErrorResponse(message));
        } catch (IOException ioException) {
            System.err.println("Failed to send error response to Client " + clientId);
        }
    }

    private void handleLogin(LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();

        User user = userService.login(username, password);
        this.currentUser = user;
        ACTIVE_CLIENTS.put(user.getId(), this);

        try {
            sendResponse(new LoginResponse(user));
        } catch (IOException e) {
            System.err.println("Failed to send login response");
        }
    }

    private void handleRegister(RegisterRequest request) {
        User newUser;

        String role = request.getRole();
        if (role == null) {
            throw new ValidationException("Role cannot be null");
        }

        switch (role.trim().toUpperCase()) {
            case "BIDDER":
                newUser = new Bidder(request.getUsername(), request.getPassword(),
                        request.getEmail(), request.getAddress());
                break;
            case "SELLER":
                newUser = new Seller(request.getUsername(), request.getPassword(),
                        request.getEmail(), request.getAddress());
                break;
            case "ADMIN":
                newUser = new Admin(request.getUsername(), request.getPassword(),
                        request.getEmail(), request.getAddress());
                break;
            default:
                throw new ValidationException("Invalid role specified");
        }

        userService.register(newUser);
        try {
            sendResponse(new SuccessResponse("Register successful"));
        } catch (IOException e) {
            System.err.println("Failed to send register response");
        }
    }

    private void handleCreateItem(CreateItemRequest request) {
        requireRole("SELLER");
        String type = request.getType();
        String name = request.getName();
        String description = request.getDescription();
        double startingPrice = request.getStartingPrice();

        Item item = itemService.addItem(type, name, description, startingPrice, currentUser.getId());
        try {
            sendResponse(new CreateItemResponse(item));
        } catch (IOException e) {
            System.err.println("Failed to send create item response");
        }
    }

    private void handleCreateAuction(CreateAuctionRequest request) {
        requireAnyRole("ADMIN", "SELLER");
        Long itemId = request.getItemId();
        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();
        double minStep = request.getMinStep();

        Auction auction = auctionService.createAuction(
                itemId,
                startTime,
                endTime,
                minStep,
                currentUser.getId(),
                currentUser.getRole()
        );
        try {
            sendResponse(new CreateAuctionResponse(auction));
        } catch (IOException e) {
            System.err.println("Failed to send create auction response");
        }
    }

    private void handleUpdateItem(UpdateItemRequest request) {
        requireRole("SELLER");
        Item updatedItem = buildItem(
                request.getItemId(),
                request.getType(),
                request.getName(),
                request.getDescription(),
                request.getStartingPrice(),
                currentUser.getId()
        );
        itemService.updateItemForOwner(request.getItemId(), updatedItem, currentUser.getId());
        try {
            sendResponse(new SuccessResponse("Item updated successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send update item response");
        }
    }

    private void handleDeleteItem(DeleteItemRequest request) {
        requireRole("SELLER");
        itemService.deleteItemForOwner(request.getItemId(), currentUser.getId());
        try {
            sendResponse(new SuccessResponse("Item deleted successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send delete item response");
        }
    }

    private void handleUpdateAuction(UpdateAuctionRequest request) {
        requireAnyRole("ADMIN", "SELLER");
        auctionService.updateAuction(
                request.getAuctionId(),
                request.getStartTime(),
                request.getEndTime(),
                request.getMinStep(),
                currentUser.getId(),
                currentUser.getRole()
        );
        try {
            sendResponse(new SuccessResponse("Auction updated successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send update auction response");
        }
    }

    private void handleDeleteAuction(DeleteAuctionRequest request) {
        requireAnyRole("ADMIN", "SELLER");
        auctionService.deleteAuction(request.getAuctionId(), currentUser.getId(), currentUser.getRole());
        try {
            sendResponse(new SuccessResponse("Auction deleted successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send delete auction response");
        }
    }

    private void handleCancelAuction(CancelAuctionRequest request) {
        requireRole("ADMIN");
        auctionService.cancelAuction(request.getAuctionId(), currentUser.getId(), currentUser.getRole());
        try {
            sendResponse(new SuccessResponse("Auction canceled successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send cancel auction response");
        }
    }

    private void handleGetUsers() {
        requireRole("ADMIN");
        Collection<User> users = userService.getAllUsers();
        List<UserSummary> summaries = users.stream()
                .map(u -> new UserSummary(u.getId(), u.getUsername(), u.getEmail(), u.getRole(), u.isBanned()))
                .toList();
        try {
            sendResponse(new GetUsersResponse(summaries));
        } catch (IOException e) {
            System.err.println("Failed to send get users response");
        }
    }

    private void handleBanUser(BanUserRequest request) {
        requireRole("ADMIN");
        userService.setBanned(request.getUserId(), request.isBan());
        if (request.isBan()) {
            User bannedUser = userService.getAllUsers().stream()
                    .filter(u -> u.getId().equals(request.getUserId()))
                    .findFirst().orElse(null);

            if (bannedUser != null) {
                if ("SELLER".equals(bannedUser.getRole())) {
                    auctionService.cancelAuctionsBySeller(bannedUser.getId());
                } else if ("BIDDER".equals(bannedUser.getRole())) {
                    auctionService.removeBidsByBidder(bannedUser.getId());
                }
            }

            // Notify the banned user directly and force logout
            ConnectedClient bannedClient = ACTIVE_CLIENTS.get(request.getUserId());
            if (bannedClient != null) {
                bannedClient.onNotification(
                        "Tài khoản bị khóa",
                        "Tài khoản của bạn đã bị khóa. Phiên đăng nhập sẽ bị chấm dứt.", true);
            }
        }

        try {
            sendResponse(new SuccessResponse("User status updated successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send ban user response");
        }
    }

    private Item buildItem(Long itemId, String type, String name, String description,
                           double startingPrice, Long ownerId) {
        if (type == null) {
            throw new ValidationException("Item type cannot be null");
        }
        return switch (type.trim().toUpperCase()) {
            case "ART" -> new Art(itemId, name, description, startingPrice, ownerId);
            case "ELECTRONICS" -> new Electronics(itemId, name, description, startingPrice, ownerId);
            case "VEHICLE" -> new Vehicle(itemId, name, description, startingPrice, ownerId);
            default -> throw new ValidationException("Invalid item type: " + type);
        };
    }

    private void handleGetAuctions() {
        Collection<Auction> auctions = auctionService.getAllAuctions();
        Map<Long, String> usernamesById = userService.getAllUsers().stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (left, right) -> left));
        List<AuctionSummary> auctionSummaries = auctions.stream()
                .map(auction -> {
                    var highestBid = auction.getHighestBid();
                    Long highestBidderId = highestBid == null ? null : highestBid.getBidderId();
                    String highestBidderName = highestBidderId == null ? null : usernamesById.get(highestBidderId);
                    double currentAmount = highestBid == null ? auction.getStartingPrice() : highestBid.getAmount();
                    Map<Long, String> bidderNamesById = auction.getBids().stream()
                            .map(bid -> bid.getBidderId())
                            .filter(id -> id != null && usernamesById.containsKey(id))
                            .distinct()
                            .collect(Collectors.toMap(id -> id, usernamesById::get, (left, right) -> left));
                    return new AuctionSummary(
                            auction,
                            highestBidderId,
                            highestBidderName,
                            currentAmount,
                            bidderNamesById
                    );
                })
                .toList();
        try {
            sendResponse(new GetAuctionsResponse(auctionSummaries));
        } catch (IOException e) {
            System.err.println("Failed to send get auctions response");
        }
    }

    private void handleGetItems() {
        requireAnyRole("ADMIN", "SELLER", "BIDDER");

        Collection<Item> items = itemService.getAllItems();

        try {
            sendResponse(new GetItemsResponse(items));
        } catch (IOException e) {
            System.err.println("Failed to send get items response");
        }
    }
    private void handleWatchAuction(WatchAuctionRequest request) {
        this.watchingAuctionId = request.getAuctionId();
        try {
            sendResponse(new SuccessResponse("Now watching auction " + watchingAuctionId));
        } catch (IOException e) {
            System.err.println("Failed to send watch auction response");
        }
    }

    private void handlePlaceBid(PlaceBidRequest request) {
        requireRole("BIDDER");
        Long auctionId = request.getAuctionId();
        Long userId = currentUser.getId(); // Trust server session, not client
        double price = request.getPrice();

        auctionService.placeBid(auctionId, userId, price);
        try {
            sendResponse(new SuccessResponse("Bid placed successfully"));
        } catch (IOException e) {
            System.err.println("Failed to send place bid response");
        }
    }

    private void handleSetAutoBid(SetAutoBidRequest request) {
        requireRole("BIDDER");

        if (request.getMaxAmount() <= 0) {
            AutoBidManager.getInstance().removeAutoBid(request.getAuctionId(), currentUser.getId());
            try {
                sendResponse(new SuccessResponse("Đã tắt Auto-bid"));
            } catch (IOException e) {
                System.out.println("Failed to send SetAutoBid response");
            }
            return;
        }

        Auction auction = auctionService.getAuctionById(request.getAuctionId());
        AuctionValidator.validateSetAutoBid(auction, request.getMaxAmount());

        AutoBid autoBid = new AutoBid(currentUser.getId(), request.getAuctionId(), request.getMaxAmount());

        AutoBidManager.getInstance().addAutoBids(autoBid);

        // Trigger auto-bid immediately upon setup to ensure the user gets the leading position if possible
        auctionService.triggerAutoBids(request.getAuctionId());

        // Check if it's still active
        boolean stillActive = false;
        for (AutoBid activeBid : AutoBidManager.getInstance().getAutoBidsForAuction(request.getAuctionId())) {
            if (activeBid.getUserId().equals(currentUser.getId())) {
                stillActive = true;
                break;
            }
        }

        try {
            if (stillActive) {
                String msg = "Auto-bid đã được thiết lập thành công: Tối đa " + request.getMaxAmount() + " VND";
                sendResponse(new SuccessResponse(msg));
            } else {
                // Ngay cả khi bị outbid tức thì, gửi mã đặc biệt để Client không hiện Alert thừa
                sendResponse(new SuccessResponse("OUTBID_IMMEDIATELY"));
            }
        } catch (IOException e) {
            System.out.println("Failed to send SetAutoBid response");
        }
    }

    @Override
    public boolean isWatching(Long auctionId) {
        return watchingAuctionId != null && watchingAuctionId.equals(auctionId);
    }

    @Override
    public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
        try {
            sendResponse(new BidUpdateResponse(auctionId, bidderId, newPrice));
        } catch (IOException e) {
            System.err.println("Failed to notify Client " + clientId + ". Removing from observers.");
            auctionService.removeObserver(this);
        }
    }

    @Override
    public Long getUserId() {
        return currentUser != null ? currentUser.getId() : null;
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice, boolean isLeader) {
        onAutoBidOutbid(auctionId, userId, currentPrice, 0.0, 0.0, isLeader);
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                               double nextBidAmount, boolean isLeader) {
        onAutoBidOutbid(auctionId, userId, currentPrice, nextBidAmount, 0.0, isLeader);
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice,
                               double nextBidAmount, double maxAmount, boolean isLeader) {
        if (isAuthenticated() && currentUser.getId().equals(userId)) {
            System.out.println("[Server Notification] Sending AutoBidOutbid to User "
                + userId + " for Auction " + auctionId);
            try {
                sendResponse(new AutoBidOutbidResponse(auctionId, currentPrice, nextBidAmount, maxAmount, isLeader));
            } catch (IOException e) {
                System.out.println("Lỗi khi gửi thông báo Outbid cho Client " + clientId);
            }
        }
    }

    @Override
    public void onAuctionUpdated(Long auctionId, String eventType) {
        try {
            sendResponse(new AuctionUpdateResponse(auctionId, eventType));
        } catch (IOException e) {
            System.err.println("Failed to notify auction update for Client " + clientId + ". Removing from observers.");
            auctionService.removeObserver(this);
        }
    }

    @Override
    public void onNotification(String title, String message, boolean forceLogout) {
        try {
            sendResponse(new NotificationResponse(title, message, forceLogout));
            if (forceLogout) {
                // Let the client handle the UI reset, but we also close the connection or release session here
                releaseCurrentUserSession();
            }
        } catch (IOException e) {
            System.err.println("Failed to send notification to Client " + clientId);
        }
    }

    private synchronized void releaseCurrentUserSession() {
        User user = currentUser;
        if (user == null) {
            return;
        }
        currentUser = null;
        ACTIVE_CLIENTS.remove(user.getId());
        userService.releaseSession(user.getId());
    }

    public synchronized void close() {
        try {
            auctionService.removeObserver(this);
            releaseCurrentUserSession();
            // Cần đóng Stream trước, Socket sau để tránh rò rỉ bộ nhớ hoặc SocketException
            if (out != null) {
                out.close();
            }
            if (in != null) {
                in.close();
            }
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            // Ignore close errors
        }
    }
}
