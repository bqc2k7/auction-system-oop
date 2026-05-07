import com.auction.repository.AuctionRepository;
import com.auction.repository.AuctionRepositoryImpl;
import com.auction.service.AuctionService;
import com.auction.service.AuctionServiceImpl;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class AuctionServer {
    private ServerSocket server;
    public static final int PORT = 3080;
    private int index = 0;

    private AuctionService auctionService;

    public AuctionServer(){
        AuctionRepository auctionRepo = new AuctionRepositoryImpl();
        this.auctionService = new AuctionServiceImpl(auctionRepo);

        try {
            server = new ServerSocket(PORT);
            System.out.println("Auction Server Is Ready At Port: " + PORT);
            while (true) initConnection();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void initConnection() throws IOException {
        Socket clientSocket = server.accept();

        if (clientSocket.isConnected()) {
                index++;
                ConnectedClient client = new ConnectedClient(clientSocket, index, auctionService);
            new Thread(() -> {
                client.readMessages();
            }).start();
        }
    }

    public static void main(String[] args) throws IOException {
        new AuctionServer();
    }
}
