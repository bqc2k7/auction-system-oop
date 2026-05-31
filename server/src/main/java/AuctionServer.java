import com.auction.server.service.AuctionService;
import com.auction.server.service.AuctionServiceImpl;
import com.auction.server.service.ItemService;
import com.auction.server.service.ItemServiceImpl;
import com.auction.server.service.UserService;
import com.auction.server.service.UserServiceImpl;
import com.auction.server.repository.AuctionRepository;
import com.auction.server.repository.AuctionRepositoryImpl;
import com.auction.server.repository.ItemRepository;
import com.auction.server.repository.ItemRepositoryImpl;
import com.auction.server.repository.UserRepository;
import com.auction.server.repository.UserRepositoryImpl;
import com.auction.util.AppConstant;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class AuctionServer {
    public static final int PORT = AppConstant.SERVER_PORT;
    private static final int THREAD_POOL_SIZE = 50;
    private static final int SHUTDOWN_TIMEOUT_SECONDS = 5;
    private static final int STATUS_REFRESH_INTERVAL_SECONDS = 1;

    private ServerSocket server;
    private final AtomicInteger clientIdCounter = new AtomicInteger(0);
    private final ExecutorService threadPool = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
    private final ScheduledExecutorService statusRefreshExecutor = Executors.newSingleThreadScheduledExecutor();

    private AuctionService auctionService;
    private UserService userService;
    private ItemService itemService;

    private final int port;
    private volatile boolean running = false;

    public AuctionServer() {
        this(
            PORT,
            new AuctionRepositoryImpl(),
            new ItemRepositoryImpl(),
            new UserRepositoryImpl()
        );
    }

    public AuctionServer(int port,
                         AuctionRepository auctionRepository,
                         ItemRepository itemRepository,
                         UserRepository userRepository) {
        this.port = port;
        this.itemService = new ItemServiceImpl(itemRepository);
        this.auctionService = new AuctionServiceImpl(auctionRepository, itemService);
        this.userService = new UserServiceImpl(userRepository);
    }

    public void start() {
        try {
            server = new ServerSocket(port);
            System.out.println("Auction Server Is Ready At Port: " + server.getLocalPort());
            running = true;
            statusRefreshExecutor.scheduleAtFixedRate(
                    () -> auctionService.getAllAuctions(),
                    STATUS_REFRESH_INTERVAL_SECONDS,
                    STATUS_REFRESH_INTERVAL_SECONDS,
                    TimeUnit.SECONDS
            );
            while (running) {
                initConnection();
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Server exception: " + e.getMessage());
            } else {
                System.out.println("Server socket closed.");
            }
        }
    }

    public int getLocalPort() {
        if (server == null) {
            return port;
        }
        return server.getLocalPort();
    }

    public void stop() {
        running = false;
        try {
            if (server != null && !server.isClosed()) {
                server.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing server socket: " + e.getMessage());
        }

        if (statusRefreshExecutor != null && !statusRefreshExecutor.isShutdown()) {
            statusRefreshExecutor.shutdownNow();
        }

        if (threadPool != null && !threadPool.isShutdown()) {
            threadPool.shutdown();
            try {
                if (!threadPool.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    threadPool.shutdownNow();
                }
            } catch (InterruptedException e) {
                threadPool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void initConnection() throws IOException {
        Socket socket = server.accept();
        try {
            int id = clientIdCounter.incrementAndGet();
            ConnectedClient client = new ConnectedClient(socket, id, auctionService, userService, itemService);
            threadPool.submit(client::readMessages);
        } catch (Exception e) {
            System.err.println("Failed to initialize client connection: " + e.getMessage());
            if (socket != null && !socket.isClosed()) {
                try {
                    socket.close();
                } catch (IOException ex) {
                    System.err.println("Error closing socket: " + ex.getMessage());
                }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        AuctionServer server = new AuctionServer();
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start();
    }
}
