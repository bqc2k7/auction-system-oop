package com.auction.client;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Client {
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private Scanner scanner;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public Client(){
        try {
            socket = new Socket("localhost", 3080);
            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());
            scanner = new Scanner(System.in);

            System.out.println("=== CONNECTED TO AUCTION SERVER ===");
            System.out.println("Pricing Syntax: BID|<Auction ID>|<User ID>|<Price>");
            System.out.println("Example: BID|1|2|500.0");
            System.out.println("Enter EXIT to quit\n");

            startListeningThread();
            writeMessages();
        } catch (Exception e) {
            System.out.println("Couldn't connect to Server. Please check if the Server is running or not!");
        }
    }

    private void startListeningThread() {
        executor.submit(() -> {
            try {
                while (true) {
                    String serverMsg = in.readUTF();

                    if (serverMsg.startsWith("UPDATE|")) {
                        String[] parts = serverMsg.split("\\|");
                        System.out.println("\n[NOTIFICATION FROM SERVER] Session " + parts[1] +
                        " has been placed by User " + parts[2] + " with new price: $" + parts[3]);
                    }

                    else  {
                        System.out.println("\n[SERVER]: " + serverMsg);
                    }

                    System.out.print("Enter command: ");
                }
            } catch (IOException e) {
                System.out.println("\n[SYSTEM] DISCONNECTED FROM SERVER");
            }
        });
    }

    private void writeMessages() throws IOException {
        String line = "";
        System.out.printf("Enter command: ");
        while (true) {
            line = scanner.nextLine();
            if (line.equals("EXIT")) {
                break;
            }

            out.writeUTF(line);
        }
        close();
    }

    private void close() throws IOException {
        try {
            executor.shutdownNow();
            socket.close();
            in.close();
            out.close();
            scanner.close();
        } catch (IOException e) {
            // Ignore close errors
        }
        System.exit(0);
    }

    public static void main(String[] args) {
        new Client();
    }
}
