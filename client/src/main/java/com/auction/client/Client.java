package com.auction.client;

import com.auction.network.Request;
import com.auction.network.Response;
import com.auction.util.AppConstant;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class Client {
    private static final int SERVER_PORT = AppConstant.SERVER_PORT;
    private static final String SERVER_HOST = "localhost";
    private static final int CONNECTION_TIMEOUT = 5000; // 5 seconds

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean isConnected = false;

    // Callback cho UI - hỗ trợ callback per-request
    private ResponseListener responseListener;
    private final Queue<Consumer<Response>> callbackQueue = new LinkedBlockingQueue<>();

    public interface ResponseListener {
        void onResponseReceived(Response response);
    }

    public Client() {
        try {
            System.out.println("Connecting to Auction Server at " + SERVER_HOST + ":" + SERVER_PORT + "...");

            socket = new Socket();
            socket.connect(new java.net.InetSocketAddress(SERVER_HOST, SERVER_PORT), CONNECTION_TIMEOUT);

            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush(); // Send stream header immediately to prevent deadlock
            in = new ObjectInputStream(socket.getInputStream());

            isConnected = true;
            System.out.println("=== CONNECTED TO AUCTION SERVER ===");

            startListeningThread();
        } catch (SocketTimeoutException e) {
            System.err.println("Connection timeout! Server may not be running or port " + SERVER_PORT + " is blocked.");
            isConnected = false;
        } catch (IOException e) {
            System.err.println("Couldn't connect to Server: " + e.getMessage());
            System.err.println("Please check if the Server is running on port " + SERVER_PORT);
            isConnected = false;
        } catch (Exception e) {
            System.err.println("Unexpected error connecting to server: " + e.getMessage());
            isConnected = false;
        }
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setResponseListener(ResponseListener listener) {
        this.responseListener = listener;
    }

    /**
     * Gửi request với callback handler riêng (tránh ghi đè listener)
     */
    public void sendRequest(Request request, Consumer<Response> callback) {
        if (callback != null) {
            callbackQueue.offer(callback);
        }
        sendRequest(request);
    }

    /**
     * Gửi request với callback handler riêng và timeout (tránh ghi đè listener)
     */
    public void sendRequestWithTimeout(Request request, Consumer<Response> callback, long timeoutSeconds) {
        if (callback != null) {
            callbackQueue.offer(callback);
        }

        // Set timeout cho request này
        ScheduledExecutorService timeoutExecutor = new ScheduledThreadPoolExecutor(1);
        timeoutExecutor.schedule(() -> {
            // Nếu callback vẫn còn trong queue sau timeout, nghĩa là chưa nhận response
            if (callbackQueue.contains(callback)) {
                // Tạo response timeout
                Response timeoutResponse = new Response(
                        false,
                        "Timeout: Server không phản hồi trong " + timeoutSeconds + " giây", null);
                handleResponse(timeoutResponse);
            }
        }, timeoutSeconds, TimeUnit.SECONDS);

        sendRequest(request);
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
        // Ưu tiên callback của request cụ thể
        Consumer<Response> callback = callbackQueue.poll();
        if (callback != null) {
            callback.accept(res);
        } else if (responseListener != null) {
            // Fallback: sử dụng global listener nếu không có callback
            responseListener.onResponseReceived(res);
        } else {
            // Default behavior nếu không có listener
            if ("UPDATE".equals(res.getMessage())) {
                Object[] parts = (Object[]) res.getData();
                System.out.println("\n[NOTIFICATION] Auction " + parts[0]
                        + " bid by User " + parts[1] + " at price: $" + parts[2]);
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
