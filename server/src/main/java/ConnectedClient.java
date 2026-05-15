import com.auction.model.Admin;
import com.auction.model.Auction;
import com.auction.model.AutoBid;
import com.auction.model.Bidder;
import com.auction.model.Item;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.CreateAuctionRequest;
import com.auction.network.dto.CreateAuctionResponse;
import com.auction.network.dto.CreateItemRequest;
import com.auction.network.dto.CreateItemResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetAuctionsRequest;
import com.auction.network.dto.GetAuctionsResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.LoginResponse;
import com.auction.network.dto.PlaceBidRequest;
import com.auction.network.dto.RegisterRequest;
import com.auction.network.dto.SetAutoBidRequest;
import com.auction.network.dto.SuccessResponse;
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

public class ConnectedClient implements AuctionObserver {
    private final Socket clientSocket;
    private final ObjectInputStream in;
    private final ObjectOutputStream out;
    private final int clientId;
    private final AuctionService auctionService;
    private final UserService userService;
    private final ItemService itemService;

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
        if (!role.equals(currentUser.getRole())) {
            throw new SecurityException("Unauthorized: Requires " + role + " role");
        }
    }

    private void requireAnyRole(String... roles) {
        if (!isAuthenticated()) {
            throw new SecurityException("Authentication required");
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
            } else if (req instanceof WatchAuctionRequest request) {
                handleWatchAuction(request);
            } else if (req instanceof GetAuctionsRequest request) {
                handleGetAuctions();
            } else if (req instanceof SetAutoBidRequest request) {
                handleSetAutoBid(request);
            } else if (req instanceof GetItemsRequest) {
                handleGetItems();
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

        Item item = itemService.addItem(type, name, description, startingPrice);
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

        Auction auction = auctionService.createAuction(itemId, startTime, endTime, minStep);
        try {
            sendResponse(new CreateAuctionResponse(auction));
        } catch (IOException e) {
            System.err.println("Failed to send create auction response");
        }
    }

    private void handleGetAuctions() {
        Collection<Auction> auctions = auctionService.getAllAuctions();
        try {
            sendResponse(new GetAuctionsResponse(auctions));
        } catch (IOException e) {
            System.err.println("Failed to send get auctions response");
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

    private void handleGetItems() {
        requireAnyRole("BIDDER", "SELLER", "ADMIN");
        Collection<Item> items = itemService.getAllItems();
        try {
            sendResponse(new GetItemsResponse(items));
        } catch (IOException e) {
            System.err.println("Failed to send get items response");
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

        try {
            sendResponse(new SuccessResponse("Auto-bid đã được thiết lập: Max $" + request.getMaxAmount()));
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
        if (!isWatching(auctionId)) {
            return;
        }
        try {
            sendResponse(new BidUpdateResponse(auctionId, bidderId, newPrice));
        } catch (IOException e) {
            System.err.println("Failed to notify Client " + clientId + ". Removing from observers.");
            auctionService.removeObserver(this);
        }
    }

    @Override
    public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice) {
        if (isAuthenticated() && currentUser.getId().equals(userId) && isWatching(auctionId)) {
            try {
                sendResponse(new AutoBidOutbidResponse(auctionId, currentPrice));
            } catch (IOException e) {
                System.out.println("Lỗi khi gửi thông báo Outbid cho Client " + clientId);
            }
        }
    }

    public void close() {
        try {
            auctionService.removeObserver(this);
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
