import com.auction.model.Auction;
import com.auction.model.Item;
import com.auction.model.User;
import com.auction.network.Request;
import com.auction.network.Response;
import com.auction.network.dto.CreateAuctionRequest;
import com.auction.network.dto.PlaceBidRequest;
import com.auction.server.service.AuctionObserver;
import com.auction.server.service.AuctionService;
import com.auction.server.service.ItemService;
import com.auction.server.service.UserService;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.Collection;

public class ConnectedClient implements AuctionObserver {
    private static final int AUCTION_ID_INDEX = 0;
    private static final int USER_ID_INDEX = 1;
    private static final int PRICE_INDEX = 2;
    private static final int CREATE_ITEM_PRICE_INDEX = 3;
    private static final int CREATE_AUCTION_END_TIME_INDEX = 3;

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

    private void sendResponse(Response response) throws IOException {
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
                if (obj instanceof Request) {
                    Request req = (Request) obj;
                    processRequest(req);
                } else {
                    sendErrorResponse("Unsupported payload");
                }

            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client #" + clientId + " disconnected");
        } catch (Exception e) {
            System.err.println("Error processing message from Client " + clientId + ": " + e.getMessage());
        } finally {
            close();
        }
    }

    private void processRequest(Request req) {
        if (req == null || req.getType() == null) {
            sendErrorResponse("Invalid request type");
            return;
        }

        System.out.println("Client " + clientId + " sent: " + req.getType());

        try {
            switch (req.getType()) {
                case PLACE_BID:
                    handlePlaceBid(req.getData());
                    break;
                case LOGIN:
                    handleLogin(req.getData());
                    break;
                case REGISTER:
                    handleRegister(req.getData());
                    break;
                case CREATE_ITEM:
                    handleCreateItem(req.getData());
                    break;
                case CREATE_AUCTION:
                    handleCreateAuction(req.getData());
                    break;
                case GET_AUCTIONS:
                    handleGetAuctions();
                    break;
                case WATCH_AUCTION:
                    handleWatchAuction(req.getData());
                    break;
                default:
                    String message = "Unhandled request type: " + req.getType();
                    System.out.println(message);
                    sendErrorResponse(message);
                    break;
            }
        } catch (Exception e) {
            sendErrorResponse(e.getMessage());
        }
    }

    private void sendErrorResponse(String message) {
        try {
            Response response = new Response(false, message, null);
            sendResponse(response);
        } catch (IOException ioException) {
            System.err.println("Failed to send error response to Client " + clientId);
        }
    }

    private void handleLogin(Object data) {
        if (data instanceof String[]) {
            String[] credentials = (String[]) data;
            String username = credentials[0];
            String password = credentials[1];

            User user = userService.login(username, password);
            this.currentUser = user;

            try {
                Response response = new Response(true, "Login successful", user);
                sendResponse(response);
            } catch (IOException e) {
                System.err.println("Failed to send login response");
            }
        } else {
            throw new IllegalArgumentException("Invalid data type for LOGIN");
        }
    }

    private void handleRegister(Object data) {
        if (data instanceof User) {
            userService.register((User) data);
            try {
                sendResponse(new Response(true, "Register successful", null));
            } catch (IOException e) {
                System.err.println("Failed to send register response");
            }
        } else {
            throw new IllegalArgumentException("Invalid data type for REGISTER");
        }
    }

    private void handleCreateItem(Object data) {
        requireRole("SELLER");
        if (data instanceof Object[]) {
            Object[] parts = (Object[]) data;
            String type = (String) parts[0];
            String name = (String) parts[1];
            String description = (String) parts[2];
            double startingPrice = ((Number) parts[CREATE_ITEM_PRICE_INDEX]).doubleValue();

            Item item = itemService.addItem(type, name, description, startingPrice);
            try {
                sendResponse(new Response(true, "Item created", item));
            } catch (IOException e) {
                System.err.println("Failed to send create item response");
            }
        } else {
            throw new IllegalArgumentException("Invalid data type for CREATE_ITEM");
        }
    }

    private void handleCreateAuction(Object data) {
        requireAnyRole("ADMIN", "SELLER");
        if (data instanceof CreateAuctionRequest) {
            CreateAuctionRequest request = (CreateAuctionRequest) data;
            Long id = request.getId();
            Long itemId = request.getItemId();
            LocalDateTime startTime = request.getStartTime();
            LocalDateTime endTime = request.getEndTime();

            auctionService.createAuction(id, itemId, startTime, endTime);
            try {
                sendResponse(new Response(true, "Auction created", null));
            } catch (IOException e) {
                System.err.println("Failed to send create auction response");
            }
        } else {
            throw new IllegalArgumentException("Invalid data type for CREATE_AUCTION");
        }
    }

    private void handleGetAuctions() {
        Collection<Auction> auctions = auctionService.getAllAuctions();
        try {
            sendResponse(new Response(true, "Auctions retrieved", auctions));
        } catch (IOException e) {
            System.err.println("Failed to send get auctions response");
        }
    }

    private void handleWatchAuction(Object data) {
        if (data instanceof Long) {
            this.watchingAuctionId = (Long) data;
            try {
                sendResponse(new Response(true, "Now watching auction " + watchingAuctionId, null));
            } catch (IOException e) {
                System.err.println("Failed to send watch auction response");
            }
        } else {
            throw new IllegalArgumentException("Invalid data type for WATCH_AUCTION");
        }
    }

    private void handlePlaceBid(Object data) {
        requireRole("BIDDER");
        Long auctionId;
        Long userId;
        double price;

        if (data instanceof PlaceBidRequest) {
            PlaceBidRequest request = (PlaceBidRequest) data;
            auctionId = request.getAuctionId();
            userId = currentUser.getId(); // Trust server session, not client
            price = request.getPrice();
        } else {
            throw new IllegalArgumentException("Invalid data type for PLACE_BID");
        }

        auctionService.placeBid(auctionId, userId, price);
        try {
            sendResponse(new Response(true, "Bid placed successfully", null));
        } catch (IOException e) {
            System.err.println("Failed to send place bid response");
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
            Response response = new Response(true, "UPDATE", new Object[]{auctionId, bidderId, newPrice});
            sendResponse(response);
        } catch (IOException e) {
            System.err.println("Failed to notify Client " + clientId + ". Removing from observers.");
            auctionService.removeObserver(this);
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
