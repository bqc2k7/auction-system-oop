import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.Response;
import com.auction.service.AuctionObserver;
import com.auction.service.AuctionService;

import java.io.BufferedInputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.IOException;
import java.net.Socket;

public class ConnectedClient implements AuctionObserver {
    private Socket clientSocket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private int ID;

    private AuctionService service;

    public ConnectedClient(Socket clientSocket, int ID, AuctionService service) {
        this.clientSocket = clientSocket;
        this.ID = ID;
        this.service = service;

        try {
            System.out.println("Client " + ID + ": Client Connected");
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
                    System.out.println("Client " + ID + " sent: " + req.getType());

                    if (req.getType() == RequestType.PLACE_BID) {
                        Object data = req.getData();
                        Long auctionId;
                        Long userId;
                        double price;
                        
                        if (data

                                instanceof Object[]) {
                            Object[] parts = (Object[]) data;
                            auctionId = ((Number) parts[0]).longValue();
                            userId = ((Number) parts[1]).longValue();
                            price = ((Number) parts[2]).doubleValue();
                        } else if (data instanceof String) {
                            String[] parts = ((String) data).split("\\|");
                            auctionId = Long.parseLong(parts[0]);
                            userId = Long.parseLong(parts[1]);
                            price = Double.parseDouble(parts[2]);
                        } else {
                            throw new IllegalArgumentException("Invalid data type for PLACE_BID");
                        }

                        service.placeBid(auctionId, userId, price);
                    }
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client " + ID + " Is Disconnected");
        } catch (Exception e) {
            System.out.println("Error processing message from Client " + ID + ": " + e.getMessage());
            e.printStackTrace();
        } finally {
            close();
        }
    }

    @Override
    public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
        try {
            Response response = new Response(true, "UPDATE", new Object[]{auctionId, bidderId, newPrice});
            out.writeObject(response);
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void close(){
        try {
            service.removeObserver(this);

            if (clientSocket != null) clientSocket.close();
            if (in != null) in.close();
            if (out != null) out.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
