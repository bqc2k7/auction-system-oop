# Network DTO Refactoring Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor the server's network layer to dispatch incoming requests directly using DTOs and `instanceof` pattern matching, replacing the generic `Request` wrapper.

**Architecture:** We will introduce a new `GetAuctionsRequest` DTO to represent the parameter-less GET request. Then, we will modify `ConnectedClient` to accept a raw `Object` from the input stream and route it to the appropriate handler method using an `if-else` chain with `instanceof`, updating the handler signatures to accept these specific DTOs.

**Tech Stack:** Java, Java Sockets, Java Serialization.

---

### Task 1: Create GetAuctionsRequest DTO

**Files:**
- Create: `shared/src/main/java/com/auction/network/dto/GetAuctionsRequest.java`

- [ ] **Step 1: Write the failing test (Compilation Check)**

Run: `mvn compile -pl shared`
Expected: Passes (no new code yet)

- [ ] **Step 2: Write minimal implementation**

```java
// shared/src/main/java/com/auction/network/dto/GetAuctionsRequest.java
package com.auction.network.dto;

import java.io.Serializable;

public class GetAuctionsRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    public GetAuctionsRequest() {
    }
}
```

- [ ] **Step 3: Run test to verify it passes**

Run: `mvn clean compile -pl shared`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add shared/src/main/java/com/auction/network/dto/GetAuctionsRequest.java
git commit -m "feat(network): add GetAuctionsRequest DTO"
```

---

### Task 2: Refactor Handler Method Signatures in ConnectedClient

**Files:**
- Modify: `server/src/main/java/ConnectedClient.java`

- [ ] **Step 1: Update handleLogin, handleRegister, and handleCreateItem**

Update the signatures and remove internal casting in `server/src/main/java/ConnectedClient.java`. Note: This step will intentionally break compilation in `processRequest` until Task 3.

```java
    private void handleLogin(LoginRequest request) {
        String username = request.getUsername();
        String password = request.getPassword();

        User user = userService.login(username, password);
        this.currentUser = user;

        try {
            Response response = new Response(true, "Login successful", user);
            sendResponse(response);
        } catch (IOException e) {
            System.err.println("Failed to send login response");
        }
    }

    private void handleRegister(RegisterRequest request) {
        User newUser;

        switch (request.getRole().toUpperCase()) {
            case "BIDDER":
                newUser = new Bidder(request.getUsername(), request.getPassword(),
                        request.getEmail(), request.getAddress());
                break;
            case "SELLER":
                newUser = new Seller(request.getUsername(), request.getPassword(),
                        request.getEmail(), request.getAddress());
                break;
            case "ADMIN":
                newUser = new Admin(request.getUsername(), request.getPassword(),
                        request.getEmail(), request.getAddress());
                break;
            default:
                throw new IllegalArgumentException("Invalid role specified");
        }

        userService.register(newUser);
        try {
            sendResponse(new Response(true, "Register successful", null));
        } catch (IOException e) {
            System.err.println("Failed to send register response");
        }
    }

    private void handleCreateItem(CreateItemRequest request) {
        requireRole("SELLER");
        String type = request.getType();
        String name = request.getName();
        String description = request.getDescription();
        double startingPrice = request.getStartingPrice();

        Item item = itemService.addItem(type, name, description, startingPrice);
        try {
            sendResponse(new Response(true, "Item created", item));
        } catch (IOException e) {
            System.err.println("Failed to send create item response");
        }
    }
```

- [ ] **Step 2: Update handleCreateAuction, handleWatchAuction, and handlePlaceBid**

```java
    private void handleCreateAuction(CreateAuctionRequest request) {
        requireAnyRole("ADMIN", "SELLER");
        Long id = request.getId();
        Long itemId = request.getItemId();
        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();

        auctionService.createAuction(id, itemId, startTime, endTime);
        try {
            sendResponse(new Response(true, "Auction created", null));
        } catch (IOException e) {
            System.err.println("Failed to send create auction response");
        }
    }

    private void handleWatchAuction(WatchAuctionRequest request) {
        this.watchingAuctionId = request.getAuctionId();
        try {
            sendResponse(new Response(true, "Now watching auction " + watchingAuctionId, null));
        } catch (IOException e) {
            System.err.println("Failed to send watch auction response");
        }
    }

    private void handlePlaceBid(PlaceBidRequest request) {
        requireRole("BIDDER");
        Long auctionId = request.getAuctionId();
        Long userId = currentUser.getId(); // Trust server session, not client
        double price = request.getPrice();

        auctionService.placeBid(auctionId, userId, price);
        try {
            sendResponse(new Response(true, "Bid placed successfully", null));
        } catch (IOException e) {
            System.err.println("Failed to send place bid response");
        }
    }
```
*(No compilation check here as `processRequest` is still broken)*

- [ ] **Step 3: Commit**

```bash
git add server/src/main/java/ConnectedClient.java
git commit -m "refactor(server): update ConnectedClient handler signatures to accept DTOs"
```

---

### Task 3: Refactor readMessages and processRequest

**Files:**
- Modify: `server/src/main/java/ConnectedClient.java`

- [ ] **Step 1: Refactor readMessages to parse generic Object**

```java
    public void readMessages() {
        try {
            while (true) {
                Object obj = in.readObject();
                processRequest(obj);
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client #" + clientId + " disconnected");
        } catch (Exception e) {
            System.err.println("Error processing message from Client " + clientId + ": " + e.getMessage());
        } finally {
            close();
        }
    }
```

- [ ] **Step 2: Refactor processRequest to use instanceof routing**

Ensure to add `import com.auction.network.dto.GetAuctionsRequest;` at the top of the file if not already present. Note: We use Java 16+ Pattern Matching for `instanceof`.

```java
    private void processRequest(Object req) {
        if (req == null) {
            sendErrorResponse("Invalid request: null payload");
            return;
        }

        System.out.println("Client " + clientId + " sent: " + req.getClass().getSimpleName());

        try {
            if (req instanceof PlaceBidRequest request) {
                handlePlaceBid(request);
            } else if (req instanceof LoginRequest request) {
                handleLogin(request);
            } else if (req instanceof RegisterRequest request) {
                handleRegister(request);
            } else if (req instanceof CreateItemRequest request) {
                handleCreateItem(request);
            } else if (req instanceof CreateAuctionRequest request) {
                handleCreateAuction(request);
            } else if (req instanceof WatchAuctionRequest request) {
                handleWatchAuction(request);
            } else if (req instanceof GetAuctionsRequest request) {
                handleGetAuctions();
            } else {
                String message = "Unhandled request type: " + req.getClass().getSimpleName();
                System.out.println(message);
                sendErrorResponse(message);
            }
        } catch (Exception e) {
            sendErrorResponse(e.getMessage());
        }
    }
```

- [ ] **Step 3: Compile and Test**

Run: `mvn clean compile -pl shared,server`
Expected: BUILD SUCCESS. This confirms the signatures align and there are no syntax errors in the refactored network layer.

- [ ] **Step 4: Commit**

```bash
git add server/src/main/java/ConnectedClient.java
git commit -m "refactor(server): replace Request wrapper with DTO instanceof dispatch"
```