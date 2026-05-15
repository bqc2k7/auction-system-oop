# Auto-bidding (Proxy Bidding) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement an automated bidding system (Proxy Bidding) where users set a maximum price, and the system automatically outbids competitors by a predefined increment until the maximum is reached.

**Architecture:** 
- A new `AutoBid` model and DTOs in the `shared` module for communication.
- An `AutoBidManager` in the `server` module to track active auto-bids in memory.
- Integration into `AuctionServiceImpl.placeBid` to trigger automatic responses when a new bid is placed.
- Observer pattern updates to notify clients when they are outbid or when their auto-bid limit is reached.

**Tech Stack:** Java, JavaFX, Socket-based networking (Object streams).

---

### Task 1: Shared Models & DTOs

**Files:**
- Create: `shared/src/main/java/com/auction/model/AutoBid.java`
- Create: `shared/src/main/java/com/auction/network/dto/SetAutoBidRequest.java`
- Create: `shared/src/main/java/com/auction/network/dto/AutoBidOutbidResponse.java`
- Create: `shared/src/main/java/com/auction/util/BidIncrementUtil.java`

- [ ] **Step 1: Create `AutoBid.java`**
```java
package com.auction.model;

import java.io.Serializable;

public class AutoBid implements Serializable {
    private static final long serialVersionUID = 1L;
    private final Long userId;
    private final Long auctionId;
    private double maxAmount;

    public AutoBid(Long userId, Long auctionId, double maxAmount) {
        this.userId = userId;
        this.auctionId = auctionId;
        this.maxAmount = maxAmount;
    }

    public Long getUserId() { return userId; }
    public Long getAuctionId() { return auctionId; }
    public double getMaxAmount() { return maxAmount; }
    public void setMaxAmount(double maxAmount) { this.maxAmount = maxAmount; }
}
```

- [ ] **Step 2: Create `SetAutoBidRequest.java`**
```java
package com.auction.network.dto;

import java.io.Serializable;

public record SetAutoBidRequest(Long auctionId, double maxAmount) implements Serializable {}
```

- [ ] **Step 3: Create `AutoBidOutbidResponse.java`**
```java
package com.auction.network.dto;

import java.io.Serializable;

public record AutoBidOutbidResponse(Long auctionId, double currentPrice) implements Serializable {}
```

- [ ] **Step 4: Create `BidIncrementUtil.java`**
```java
package com.auction.util;

public class BidIncrementUtil {
    public static double calculateIncrement(double currentPrice) {
        if (currentPrice < 10) return 0.5;
        if (currentPrice < 50) return 1.0;
        if (currentPrice < 100) return 5.0;
        if (currentPrice < 500) return 10.0;
        if (currentPrice < 1000) return 25.0;
        if (currentPrice < 5000) return 50.0;
        return 100.0;
    }
}
```

- [ ] **Step 5: Commit**
```bash
git add shared/src/main/java/com/auction/model/AutoBid.java shared/src/main/java/com/auction/network/dto/SetAutoBidRequest.java shared/src/main/java/com/auction/network/dto/AutoBidOutbidResponse.java shared/src/main/java/com/auction/util/BidIncrementUtil.java
git commit -m "feat(shared): add AutoBid models, DTOs and utility"
```

### Task 2: Server-side Manager

**Files:**
- Create: `server/src/main/java/com/auction/server/manager/AutoBidManager.java`

- [ ] **Step 1: Create `AutoBidManager.java`**
Implement a thread-safe singleton manager to store auto-bids.
```java
package com.auction.server.manager;

import com.auction.model.AutoBid;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AutoBidManager {
    private static volatile AutoBidManager instance;
    private final Map<Long, Map<Long, AutoBid>> autoBids; // auctionId -> (userId -> AutoBid)

    private AutoBidManager() {
        this.autoBids = new ConcurrentHashMap<>();
    }

    public static AutoBidManager getInstance() {
        if (instance == null) {
            synchronized (AutoBidManager.class) {
                if (instance == null) instance = new AutoBidManager();
            }
        }
        return instance;
    }

    public void addAutoBid(AutoBid autoBid) {
        autoBids.computeIfAbsent(autoBid.getAuctionId(), k -> new ConcurrentHashMap<>())
                .put(autoBid.getUserId(), autoBid);
    }

    public Collection<AutoBid> getAutoBidsForAuction(Long auctionId) {
        Map<Long, AutoBid> auctionBids = autoBids.get(auctionId);
        return auctionBids != null ? auctionBids.values() : java.util.Collections.emptyList();
    }

    public void removeAutoBid(Long auctionId, Long userId) {
        Map<Long, AutoBid> auctionBids = autoBids.get(auctionId);
        if (auctionBids != null) {
            auctionBids.remove(userId);
        }
    }
}
```

- [ ] **Step 2: Commit**
```bash
git add server/src/main/java/com/auction/server/manager/AutoBidManager.java
git commit -m "feat(server): add AutoBidManager for tracking auto-bids"
```

### Task 3: Integrate Logic into `AuctionServiceImpl`

**Files:**
- Modify: `server/src/main/java/com/auction/server/service/AuctionServiceImpl.java`

- [ ] **Step 1: Implement `checkAndTriggerAutoBids` logic**
Modify `placeBid` to call a new private method that handles auto-bidding.
```java
// Inside AuctionServiceImpl.java

private final com.auction.server.manager.AutoBidManager autoBidManager = com.auction.server.manager.AutoBidManager.getInstance();

@Override
public void placeBid(Long auctionId, Long userId, double bidPrice) {
    // Existing logic...
    AuctionValidator.validatePlaceBid(auctionId, userId, bidPrice);
    Auction auction = manager.getAuction(auctionId);
    AuctionValidator.validateAuctionExists(auction, auctionId);
    
    LocalDateTime now = LocalDateTime.now();
    Bid bid = new Bid(null, auctionId, userId, bidPrice, now);
    manager.placeBid(auctionId, bid);
    
    auctionRepository.save(manager.getAllAuctions());
    notifyObservers(auctionId, userId, bidPrice);

    // NEW: Trigger auto-bids
    processAutoBids(auctionId, userId, bidPrice);
}

private void processAutoBids(Long auctionId, Long lastBidderId, double currentPrice) {
    Collection<AutoBid> activeAutoBids = autoBidManager.getAutoBidsForAuction(auctionId);
    
    for (AutoBid autoBid : activeAutoBids) {
        if (autoBid.getUserId().equals(lastBidderId)) continue;

        double increment = com.auction.util.BidIncrementUtil.calculateIncrement(currentPrice);
        double nextBid = currentPrice + increment;

        if (nextBid <= autoBid.getMaxAmount()) {
            // Self-call to placeBid for the auto-bidder
            // Note: This might trigger recursion, which is intended but needs care.
            // Auction.addBid handles the "greater than highest bid" check.
            try {
                placeBid(auctionId, autoBid.getUserId(), nextBid);
                return; // Only one auto-bid triggers at a time to maintain sequence
            } catch (Exception e) {
                System.err.println("Auto-bid failed for user " + autoBid.getUserId() + ": " + e.getMessage());
            }
        } else {
            // Notify user they've been outbid and max limit reached
            notifyOutbid(auctionId, autoBid.getUserId(), currentPrice);
        }
    }
}

private void notifyOutbid(Long auctionId, Long userId, double currentPrice) {
    // This will need a new method in AuctionObserver or a specific notification mechanism
    // For now, let's assume we use the existing observer pattern or a new specialized one.
}
```

- [ ] **Step 2: Commit**
```bash
git add server/src/main/java/com/auction/server/service/AuctionServiceImpl.java
git commit -m "feat(server): integrate auto-bid logic into placeBid"
```

### Task 4: Network and Client Handling

**Files:**
- Modify: `server/src/main/java/ConnectedClient.java`
- Modify: `server/src/main/java/com/auction/server/service/AuctionObserver.java`
- Modify: `server/src/main/java/com/auction/server/service/AuctionServiceImpl.java`

- [ ] **Step 1: Update `AuctionObserver` and `AuctionServiceImpl`**
Add `onAutoBidOutbid` to the observer interface.
```java
// AuctionObserver.java
void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice);

// AuctionServiceImpl.java -> notifyOutbid
private void notifyOutbid(Long auctionId, Long userId, double currentPrice) {
    for (AuctionObserver observer : observers) {
        observer.onAutoBidOutbid(auctionId, userId, currentPrice);
    }
}
```

- [ ] **Step 2: Handle `SetAutoBidRequest` in `ConnectedClient`**
```java
// Inside processRequest
if (req instanceof SetAutoBidRequest request) {
    handleSetAutoBid(request);
}

private void handleSetAutoBid(SetAutoBidRequest request) {
    requireRole("BIDDER");
    AutoBid autoBid = new AutoBid(currentUser.getId(), request.auctionId(), request.maxAmount());
    autoBidManager.addAutoBid(autoBid);
    try {
        sendResponse(new SuccessResponse("Auto-bid set to " + request.maxAmount()));
    } catch (IOException e) {
        e.printStackTrace();
    }
}

@Override
public void onAutoBidOutbid(Long auctionId, Long userId, double currentPrice) {
    if (currentUser != null && currentUser.getId().equals(userId)) {
        try {
            sendResponse(new AutoBidOutbidResponse(auctionId, currentPrice));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
```

- [ ] **Step 3: Commit**
```bash
git add server/src/main/java/ConnectedClient.java server/src/main/java/com/auction/server/service/AuctionObserver.java
git commit -m "feat(network): handle auto-bid requests and outbid notifications"
```

### Task 5: Client UI (JavaFX)

**Files:**
- Modify: `client/src/main/java/com/auction/client/controller/DashboardController.java`
- Modify: `client/src/main/resources/com/auction/client/view/dashboard-view.fxml`

- [ ] **Step 1: Update FXML**
Add a "Max Price" TextField and "Auto-bid" Button. (Manual FXML edit or Scene Builder).

- [ ] **Step 2: Update Controller**
Handle the button click and listen for `AutoBidOutbidResponse`.
```java
// Inside DashboardController
@FXML
private TextField maxPriceField;

@FXML
private void onAutoBidClicked() {
    double maxPrice = Double.parseDouble(maxPriceField.getText());
    client.sendRequest(new SetAutoBidRequest(currentAuction.getId(), maxPrice));
}

// In message handler
if (response instanceof AutoBidOutbidResponse res) {
    Platform.runLater(() -> {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Outbid!");
        alert.setHeaderText("Someone bid higher than your max price: " + res.currentPrice());
        alert.setContentText("Do you want to set a new max price?");
        if (alert.showAndWait().get() == ButtonType.OK) {
            // Focus on maxPriceField
        }
    });
}
```

- [ ] **Step 3: Commit**
```bash
git add client/src/main/java/com/auction/client/controller/DashboardController.java client/src/main/resources/com/auction/client/view/dashboard-view.fxml
git commit -m "feat(client): add auto-bid UI and outbid popup"
```
