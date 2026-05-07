package com.auction.client;

import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Client {
    private static final int SERVER_PORT = 3080;
    private static final String SERVER_HOST = "localhost";

    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    private Scanner scanner;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public Client() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            scanner = new Scanner(System.in);

            System.out.println("=== CONNECTED TO AUCTION SERVER ===");
            System.out.println("Pricing Syntax: <Auction ID>|<User ID>|<Price>");
            System.out.println("Example: 1|2|500.0");
            System.out.println("Enter EXIT to quit\n");

            startListeningThread();
            writeMessages();
        } catch (Exception e) {
            System.err.println("Couldn't connect to Server. Please check if the Server is running!");
        }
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
        if ("UPDATE".equals(res.getMessage())) {
            Object[] parts = (Object[]) res.getData();
            System.out.println("\n[NOTIFICATION] Auction " + parts[0]
                    + " bid by User " + parts[1] + " at price: $" + parts[2]);
        } else {
            System.out.println("\n[SERVER]: " + res.getMessage());
        }
        System.out.print("Enter command: ");
    }

    private void writeMessages() throws IOException {
        System.out.print("Enter command: ");
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine();
            if ("EXIT".equalsIgnoreCase(line)) {
                break;
            }

            try {
                Request req = new Request(RequestType.PLACE_BID, line);
                out.writeObject(req);
                out.flush();
            } catch (IOException e) {
                System.err.println("Failed to send message: " + e.getMessage());
                break;
            }
        }
        close();
    }

    private void close() {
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
            if (scanner != null) {
                scanner.close();
            }
        } catch (IOException e) {
            // Silent close
        }
        System.exit(0);
    }

    public static void main(String[] args) {
        new Client();
    }
}
