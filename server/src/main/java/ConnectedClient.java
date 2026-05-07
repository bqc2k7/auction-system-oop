import com.auction.server.service.AuctionObserver;
import com.auction.server.service.AuctionService;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

public class ConnectedClient implements AuctionObserver {
    private Socket clientSocket;
    private DataInputStream in;
    private DataOutputStream out;
    private int ID;

    private AuctionService service;

    public ConnectedClient(Socket clientSocket, int ID, AuctionService service) {
        this.clientSocket = clientSocket;
        this.ID = ID;
        this.service = service;

        try {
            System.out.println("Client " + ID + ": Client Connected");
            this.in = new DataInputStream(new BufferedInputStream(clientSocket.getInputStream()));
            this.out = new DataOutputStream(clientSocket.getOutputStream());

            this.service.addObserver(this);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void readMessages() {
        try {
            while (true) {
                String msg = in.readUTF();
                System.out.println("Client " + ID + " sent: " + msg);

                //"BID|auctionId|userId|price"
                if (msg.startsWith("BID|")) {
                    String[] parts = msg.split("\\|");
                    Long auctionId = Long.parseLong(parts[1]);
                    Long userId = Long.parseLong(parts[2]);
                    double price = Double.parseDouble(parts[3]);

                    service.placeBid(auctionId, userId, price);
                    }
                }
        } catch (IOException e) {
            System.out.println("Client " + ID + " Is Disconnected");
        } finally {
            close();
        }
    }

    @Override
    public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
        try {
            String updateMsg = "UPDATE|" + auctionId + "|" + bidderId + "|" + newPrice;
            out.writeUTF(updateMsg);
        } catch (IOException e) {
            System.err.println("Failed to notify Client " + ID + ". Removing from observers.");
            service.removeObserver(this);
        }
    }

    public void close(){
        try {
            service.removeObserver(this);

            clientSocket.close();
            in.close();
            out.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
