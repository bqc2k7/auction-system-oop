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
  private int id;
  private static final int AUCTION_ID_INDEX = 1;
  private static final int USER_ID_INDEX = 2;
  private static final int PRICE_INDEX = 3;

  private AuctionService service;

  public ConnectedClient(Socket clientSocket, int id, AuctionService service) {
    this.clientSocket = clientSocket;
    this.id = id;
    this.service = service;

    try {
      System.out.println("Client " + id + ": Client Connected");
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
        System.out.println("Client " + id + " sent: " + msg);

        //"BID|auctionId|userId|price"
        if (msg.startsWith("BID|")) {
          String[] parts = msg.split("\\|");
          Long auctionId = Long.parseLong(parts[AUCTION_ID_INDEX]);
          Long userId = Long.parseLong(parts[USER_ID_INDEX]);
          double price = Double.parseDouble(parts[PRICE_INDEX]);

          service.placeBid(auctionId, userId, price);
        }
      }
    } catch (IOException e) {
      System.out.println("Client " + id + " Is Disconnected");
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
      e.printStackTrace();
    }
  }

  public void close() {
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
