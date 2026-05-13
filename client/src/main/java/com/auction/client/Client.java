package com.auction.client;

import com.auction.network.Request;
import com.auction.network.Response;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.util.AppConstant;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Client {
    private static final int SERVER_PORT = AppConstant.SERVER_PORT;
    private static final String SERVER_HOST = "localhost";

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Callback cho UI
    private ResponseListener responseListener;

    public interface ResponseListener {
        void onResponseReceived(Response response);
    }

    public Client() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush(); // Send stream header immediately to prevent deadlock
            in = new ObjectInputStream(socket.getInputStream());

            System.out.println("=== CONNECTED TO AUCTION SERVER ===");

            startListeningThread();
        } catch (Exception e) {
            System.err.println("Couldn't connect to Server. Please check if the Server is running!");
        }
    }

    public void setResponseListener(ResponseListener listener) {
        this.responseListener = listener;
    }

    private void startListeningThread() {
        executor.submit(() -> {
            try {
                while (true) {
                    Object obj = in.readObject();
                    if (obj instanceof Response) {
                        Response res = (Response) obj;
                        handleResponse(res);
                    }
                }
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("\n[SYSTEM] DISCONNECTED FROM SERVER");
            }
        });
    }

    private void handleResponse(Response res) {
        if (responseListener != null) {
            responseListener.onResponseReceived(res);
        } else {
            if ("UPDATE".equals(res.getMessage())) {
                Object data = res.getData();

                if (data instanceof BidUpdateResponse update) {
                    System.out.println("\n[NOTIFICATION] Auction " + update.getAuctionId()
                            + " bid by User " + update.getBidderId() + " at price: $" + update.getNewPrice());
                } else {
                    System.out.println("\n[NOTIFICATION] UPDATE received with unsupported payload type");
                }
            } else {
                System.out.println("\n[SERVER]: " + res.getMessage());
            }
        }
    }

    public void sendRequest(Request request) {
        if (out != null) {
            try {
                out.writeObject(request);
                out.flush();
            } catch (IOException e) {
                System.err.println("Failed to send request: " + e.getMessage());
            }
        }
    }

    public void close() {
        try {
            executor.shutdownNow();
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
