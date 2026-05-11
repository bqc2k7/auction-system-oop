# DTO Refactoring Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Standardize the communication payload between the client and server by ensuring that all network requests use Data Transfer Objects (DTOs).

**Architecture:** We will create three new DTO classes (`LoginRequest`, `RegisterRequest`, `WatchAuctionRequest`) implementing `java.io.Serializable` in the `shared` module. Then, we will update the `ConnectedClient` in the `server` module to consume these DTOs instead of raw primitives and domain entities.

**Tech Stack:** Java 17, TCP Sockets (Serialization)

---

### Task 1: Create LoginRequest DTO

**Files:**
- Create: `shared/src/main/java/com/auction/network/dto/LoginRequest.java`

- [ ] **Step 1: Write the minimal implementation**

```java
package com.auction.network.dto;

import java.io.Serializable;

public class LoginRequest implements Serializable {
  private static final long serialVersionUID = 1L;

  private final String username;
  private final String password;

  public LoginRequest(String username, String password) {
    this.username = username;
    this.password = password;
  }

  public String getUsername() {
    return username;
  }

  public String getPassword() {
    return password;
  }
}
```

- [ ] **Step 2: Commit**

```bash
git add shared/src/main/java/com/auction/network/dto/LoginRequest.java
git commit -m "feat(shared): add LoginRequest DTO"
```

### Task 2: Create RegisterRequest DTO

**Files:**
- Create: `shared/src/main/java/com/auction/network/dto/RegisterRequest.java`

- [ ] **Step 1: Write the minimal implementation**

```java
package com.auction.network.dto;

import java.io.Serializable;

public class RegisterRequest implements Serializable {
  private static final long serialVersionUID = 1L;

  private final String username;
  private final String password;
  private final String email;
  private final String address;
  private final String role;

  public RegisterRequest(String username, String password, String email, String address, String role) {
    this.username = username;
    this.password = password;
    this.email = email;
    this.address = address;
    this.role = role;
  }

  public String getUsername() {
    return username;
  }

  public String getPassword() {
    return password;
  }

  public String getEmail() {
    return email;
  }

  public String getAddress() {
    return address;
  }

  public String getRole() {
    return role;
  }
}
```

- [ ] **Step 2: Commit**

```bash
git add shared/src/main/java/com/auction/network/dto/RegisterRequest.java
git commit -m "feat(shared): add RegisterRequest DTO"
```

### Task 3: Create WatchAuctionRequest DTO

**Files:**
- Create: `shared/src/main/java/com/auction/network/dto/WatchAuctionRequest.java`

- [ ] **Step 1: Write the minimal implementation**

```java
package com.auction.network.dto;

import java.io.Serializable;

public class WatchAuctionRequest implements Serializable {
  private static final long serialVersionUID = 1L;

  private final Long auctionId;

  public WatchAuctionRequest(Long auctionId) {
    this.auctionId = auctionId;
  }

  public Long getAuctionId() {
    return auctionId;
  }
}
```

- [ ] **Step 2: Commit**

```bash
git add shared/src/main/java/com/auction/network/dto/WatchAuctionRequest.java
git commit -m "feat(shared): add WatchAuctionRequest DTO"
```

### Task 4: Refactor ConnectedClient on the Server

**Files:**
- Modify: `server/src/main/java/ConnectedClient.java`

- [ ] **Step 1: Write the modifications**

Update imports and `handleLogin`, `handleRegister`, `handleWatchAuction` methods in `server/src/main/java/ConnectedClient.java`. Run a search and replace for those specific methods. We will use standard string replacing tools to apply these method implementations exactly. Note: the actual replacement might need to be done using the `replace` tool targeting the whole method body.

```java
// Add these imports at the top
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.RegisterRequest;
import com.auction.network.dto.WatchAuctionRequest;
import com.auction.model.Bidder;
import com.auction.model.Seller;
import com.auction.model.Admin;
```

Modify `handleLogin`:
```java
    private void handleLogin(Object data) {
        if (data instanceof LoginRequest) {
            LoginRequest request = (LoginRequest) data;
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
        } else {
            throw new IllegalArgumentException("Invalid data type for LOGIN");
        }
    }
```

Modify `handleRegister`:
```java
    private void handleRegister(Object data) {
        if (data instanceof RegisterRequest) {
            RegisterRequest request = (RegisterRequest) data;
            User newUser;
            
            switch (request.getRole().toUpperCase()) {
                case "BIDDER":
                    newUser = new Bidder(request.getUsername(), request.getPassword(), request.getEmail(), request.getAddress());
                    break;
                case "SELLER":
                    newUser = new Seller(request.getUsername(), request.getPassword(), request.getEmail(), request.getAddress());
                    break;
                case "ADMIN":
                    newUser = new Admin(request.getUsername(), request.getPassword(), request.getEmail(), request.getAddress());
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
        } else {
            throw new IllegalArgumentException("Invalid data type for REGISTER");
        }
    }
```

Modify `handleWatchAuction`:
```java
    private void handleWatchAuction(Object data) {
        if (data instanceof WatchAuctionRequest) {
            WatchAuctionRequest request = (WatchAuctionRequest) data;
            this.watchingAuctionId = request.getAuctionId();
            try {
                sendResponse(new Response(true, "Now watching auction " + watchingAuctionId, null));
            } catch (IOException e) {
                System.err.println("Failed to send watch auction response");
            }
        } else {
            throw new IllegalArgumentException("Invalid data type for WATCH_AUCTION");
        }
    }
```

- [ ] **Step 2: Validate the code with Checkstyle and Tests**

Run: `mvn clean verify`
Expected: BUILD SUCCESS. If checkstyle fails, fix the code styling.

- [ ] **Step 3: Commit**

```bash
git add server/src/main/java/ConnectedClient.java
git commit -m "refactor(server): update ConnectedClient to use DTOs"
```