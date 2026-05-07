import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.Response;
import com.auction.server.service.AuctionObserver;
import com.auction.server.service.AuctionService;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ConnectedClient implements AuctionObserver {
    private static final int AUCTION_ID_INDEX = 0;
    private static final int USER_ID_INDEX = 1;
    private static final int PRICE_INDEX = 2;

    private final Socket clientSocket;
    private final ObjectInputStream in;
    private final ObjectOutputStream out;
    private final int clientId;
    private final AuctionService service;

    public ConnectedClient(Socket clientSocket, int clientId, AuctionService service) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;
        this.service = service;

        try {
            System.out.println("Client " + clientId + ": Client Connected");
            this.out = new ObjectOutputStream(clientSocket.getOutputStream());
            this.in = new ObjectInputStream(new BufferedInputStream(clientSocket.getInputStream()));

            this.service.addObserver(this);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void readMessages() {
        try {
            while (true) {
                Object obj = in.readObject();
                if (obj instanceof Request) {
                    Request req = (Request) obj;
                    processRequest(req);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client " + clientId + " Is Disconnected");
        } catch (Exception e) {
            System.err.println("Error processing message from Client " + clientId + ": " + e.getMessage());
        } finally {
            close();
        }
    }

    private void processRequest(Request req) {
        System.out.println("Client " + clientId + " sent: " + req.getType());

        if (req.getType() == RequestType.PLACE_BID) {
            handlePlaceBid(req.getData());
        }
    }

    private void handlePlaceBid(Object data) {
        Long auctionId;
        Long userId;
        double price;

        if (data instanceof Object[]) {
            Object[] parts = (Object[]) data;
            auctionId = ((Number) parts[AUCTION_ID_INDEX]).longValue();
            userId = ((Number) parts[USER_ID_INDEX]).longValue();
            price = ((Number) parts[PRICE_INDEX]).doubleValue();
        } else if (data instanceof String) {
            String[] parts = ((String) data).split("\\|");
            auctionId = Long.parseLong(parts[AUCTION_ID_INDEX]);
            userId = Long.parseLong(parts[USER_ID_INDEX]);
            price = Double.parseDouble(parts[PRICE_INDEX]);
        } else {
            throw new IllegalArgumentException("Invalid data type for PLACE_BID");
        }

        service.placeBid(auctionId, userId, price);
    }

    @Override
    public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
        try {
            Response response = new Response(true, "UPDATE", new Object[]{auctionId, bidderId, newPrice});
            out.writeObject(response);
            out.flush();
        } catch (IOException e) {
            System.err.println("Failed to notify Client " + clientId + ". Removing from observers.");
            service.removeObserver(this);
        }
    }

    public void close() {
        try {
            service.removeObserver(this);
            if (clientSocket != null) {
                clientSocket.close();
            }
            if (in != null) {
                in.close();
            }
            if (out != null) {
                out.close();
            }
        } catch (IOException e) {
            // Ignore close errors
        }
    }
}
