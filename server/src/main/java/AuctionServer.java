import com.auction.repository.AuctionRepository;
import com.auction.repository.AuctionRepositoryImpl;
import com.auction.service.AuctionService;
import com.auction.service.AuctionServiceImpl;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class AuctionServer {
    private ServerSocket server;
    public static final int PORT = 3080;
    private final AtomicInteger index = new AtomicInteger(0);
    private final ExecutorService threadPool = Executors.newCachedThreadPool();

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
            ConnectedClient client = new ConnectedClient(clientSocket, index.incrementAndGet(), auctionService);
            threadPool.submit(() -> client.readMessages());
        }
    }

    public static void main(String[] args) throws IOException {
        new AuctionServer();
    }
}
