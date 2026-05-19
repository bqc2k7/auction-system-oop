package com.auction.client;

import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import com.auction.util.AppConstant;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class Client {
    private static final int SERVER_PORT = AppConstant.SERVER_PORT;
    private static final String SERVER_HOST = "localhost";

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Queue<PendingRequest> pendingRequests = new ConcurrentLinkedQueue<>();
    private final Object writeLock = new Object();

    private ResponseListener responseListener;

    public interface ResponseListener {
        void onResponseReceived(Object response);
    }

    private static class PendingRequest {
        private final Consumer<Object> callback;
        private final AtomicBoolean completed = new AtomicBoolean(false);

        PendingRequest(Consumer<Object> callback) {
            this.callback = callback;
        }
    }

    public Client() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            System.out.println("=== CONNECTED TO AUCTION SERVER ===");

            startListeningThread();
        } catch (Exception e) {
            System.err.println("Couldn't connect to Server. Please check if the Server is running!");
        }
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed() && out != null && in != null;
    }

    public void setResponseListener(ResponseListener listener) {
        this.responseListener = listener;
    }

    private void startListeningThread() {
        executor.submit(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Object obj = in.readObject();
                    handleResponse(obj);
                }
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("\n[SYSTEM] DISCONNECTED FROM SERVER");
            }
        });
    }

    private void handleResponse(Object response) {
        if (response instanceof BidUpdateResponse
            || response instanceof AuctionUpdateResponse
            || response instanceof AutoBidOutbidResponse) {
            notifyListener(response);
            return;
        }

        PendingRequest pending = nextActivePendingRequest();
        if (pending != null && pending.completed.compareAndSet(false, true)) {
            pending.callback.accept(response);
            return;
        }

        notifyListener(response);
    }

    private PendingRequest nextActivePendingRequest() {
        PendingRequest pending;
        while ((pending = pendingRequests.poll()) != null) {
            if (!pending.completed.get()) {
                return pending;
            }
        }
        return null;
    }

    private void notifyListener(Object response) {
        if (responseListener != null) {
            responseListener.onResponseReceived(response);
        } else {
            printResponse(response);
        }
    }

    private void printResponse(Object response) {
        if (response instanceof BidUpdateResponse update) {
            System.out.println("\n[NOTIFICATION] Auction " + update.getAuctionId()
                    + " bid by User " + update.getBidderId() + " at price: $" + update.getNewPrice());
        } else if (response instanceof SuccessResponse success) {
            System.out.println("\n[SERVER]: " + success.message());
        } else if (response instanceof ErrorResponse error) {
            System.out.println("\n[SERVER ERROR]: " + error.message());
        } else if (response != null) {
            System.out.println("\n[SERVER]: Received " + response.getClass().getSimpleName());
        }
    }

    public void sendRequest(Object request) {
        if (!isConnected()) {
            System.err.println("Failed to send request: not connected to server");
            return;
        }

        try {
            synchronized (writeLock) {
                out.writeObject(request);
                out.flush();
            }
        } catch (IOException e) {
            System.err.println("Failed to send request: " + e.getMessage());
        }
    }

    public void sendRequestWithTimeout(Object request, Consumer<Object> callback, int timeoutSeconds) {
        if (!isConnected()) {
            callback.accept(new ErrorResponse("Không thể kết nối đến Server"));
            return;
        }

        PendingRequest pending = new PendingRequest(callback);
        pendingRequests.add(pending);
        sendRequest(request);

        scheduler.schedule(() -> {
            if (pending.completed.compareAndSet(false, true)) {
                callback.accept(new ErrorResponse("Server không phản hồi sau " + timeoutSeconds + " giây"));
            }
        }, timeoutSeconds, TimeUnit.SECONDS);
    }

    public void close() {
        try {
            responseListener = null;
            pendingRequests.clear();
            executor.shutdownNow();
            scheduler.shutdownNow();
            if (socket != null) {
                socket.close();
            }
            if (in != null) {
                in.close();
            }
            if (out != null) {
                out.close();
            }
        } catch (IOException e) {
            // Silent close
        }
    }
}
