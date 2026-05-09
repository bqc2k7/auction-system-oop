import com.auction.server.service.AuctionService;
import com.auction.server.service.AuctionServiceImpl;
import com.auction.server.service.ItemService;
import com.auction.server.service.ItemServiceImpl;
import com.auction.server.service.UserService;
import com.auction.server.service.UserServiceImpl;
import com.auction.server.repository.AuctionRepositoryImpl;
import com.auction.server.repository.ItemRepositoryImpl;
import com.auction.server.repository.UserRepositoryImpl;
import com.auction.util.AppConstant;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class AuctionServer {
    private ServerSocket server;
    public static final int PORT = AppConstant.SERVER_PORT;
    private final AtomicInteger clientIdCounter = new AtomicInteger(0);
    private final ExecutorService threadPool = Executors.newCachedThreadPool();

    private AuctionService auctionService;
    private UserService userService;
    private ItemService itemService;

    public AuctionServer(){
        this.auctionService = new AuctionServiceImpl(new AuctionRepositoryImpl());
        this.userService = new UserServiceImpl(new UserRepositoryImpl());
        this.itemService = new ItemServiceImpl(new ItemRepositoryImpl());

        try {
            server = new ServerSocket(PORT);
            System.out.println("Auction Server Is Ready At Port: " + PORT);
            while (true) {
                initConnection();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void initConnection() throws IOException {
        Socket socket = server.accept();
        int id = clientIdCounter.incrementAndGet();
        ConnectedClient client = new ConnectedClient(socket, id, auctionService, userService, itemService);
        threadPool.submit(client::readMessages);
    }

    public static void main(String[] args) throws IOException {
        new AuctionServer();
    }
}
