# Kế hoạch triển khai Refactor Network Response DTO

> **Dành cho Agent:** YÊU CẦU SỬ DỤNG SUB-SKILL: Sử dụng `superpowers:subagent-driven-development` (khuyến nghị) hoặc `superpowers:executing-plans` để thực hiện kế hoạch này theo từng nhiệm vụ. Các bước sử dụng cú pháp checkbox (`- [ ]`) syntax để theo dõi.

**Mục tiêu:** Tái cấu trúc lớp phản hồi mạng (network response) để sử dụng các Đối tượng Chuyển đổi Dữ liệu (DTO) cụ thể thay vì lớp bao `Response` chung, phù hợp với mô hình `instanceof` pattern matching của Java hiện đại.

**Kiến trúc:** Tạo các DTO phản hồi riêng biệt cho từng nghiệp vụ (Login, GetAuctions, CreateItem, v.v.) và các DTO `SuccessResponse`/`ErrorResponse` cho các kết quả đơn giản. Cập nhật cả `ConnectedClient` (Server) và `Client` (Client) để xử lý trực tiếp các DTO này mà không cần lớp bao.

**Công nghệ:** Java, Java Serialization, Java 17+ `instanceof` pattern matching.

---

### Nhiệm vụ 1: Tạo các DTO Phản hồi cụ thể (P2)

**Các file:**
- Tạo mới: `shared/src/main/java/com/auction/network/dto/LoginResponse.java`
- Tạo mới: `shared/src/main/java/com/auction/network/dto/GetAuctionsResponse.java`
- Tạo mới: `shared/src/main/java/com/auction/network/dto/CreateItemResponse.java`
- Tạo mới: `shared/src/main/java/com/auction/network/dto/SuccessResponse.java`
- Tạo mới: `shared/src/main/java/com/auction/network/dto/ErrorResponse.java`

- [ ] **Bước 1: Tạo `LoginResponse.java`**
```java
package com.auction.network.dto;

import com.auction.model.User;
import java.io.Serializable;

public record LoginResponse(User user) implements Serializable {
    private static final long serialVersionUID = 1L;
}
```

- [ ] **Bước 2: Tạo `GetAuctionsResponse.java`**
```java
package com.auction.network.dto;

import com.auction.model.Auction;
import java.io.Serializable;
import java.util.Collection;

public record GetAuctionsResponse(Collection<Auction> auctions) implements Serializable {
    private static final long serialVersionUID = 1L;
}
```

- [ ] **Bước 3: Tạo `CreateItemResponse.java`**
```java
package com.auction.network.dto;

import com.auction.model.Item;
import java.io.Serializable;

public record CreateItemResponse(Item item) implements Serializable {
    private static final long serialVersionUID = 1L;
}
```

- [ ] **Bước 4: Tạo `SuccessResponse.java`**
```java
package com.auction.network.dto;

import java.io.Serializable;

public record SuccessResponse(String message) implements Serializable {
    private static final long serialVersionUID = 1L;
}
```

- [ ] **Bước 5: Tạo `ErrorResponse.java`**
```java
package com.auction.network.dto;

import java.io.Serializable;

public record ErrorResponse(String message) implements Serializable {
    private static final long serialVersionUID = 1L;
}
```

- [ ] **Bước 6: Kiểm tra biên dịch và Checkstyle**
Chạy: `mvn clean compile` và `mvn checkstyle:check`

- [ ] **Bước 7: Commit P2**
```bash
git add shared/src/main/java/com/auction/network/dto/
git commit -m "feat: add specific response DTOs (P2)"
```

---

### Nhiệm vụ 2: Refactor Server và Client, xóa bỏ lớp bao Response (P1)

**Các file:**
- Chỉnh sửa: `server/src/main/java/ConnectedClient.java`
- Chỉnh sửa: `client/src/main/java/com/auction/client/Client.java`
- Xóa bỏ: `shared/src/main/java/com/auction/network/Response.java`

- [ ] **Bước 1: Cập nhật `ConnectedClient.java`**
Thay thế `sendResponse(new Response(...))` bằng các DTO trực tiếp.

```java
// Trong ConnectedClient.java
private void sendResponse(Object response) throws IOException { // Đổi kiểu tham số thành Object
    synchronized (writeLock) {
        out.writeObject(response);
        out.flush();
    }
}

private void sendErrorResponse(String message) {
    try {
        sendResponse(new ErrorResponse(message));
    } catch (IOException ioException) {
        System.err.println("Failed to send error response to Client " + clientId);
    }
}

private void handleLogin(LoginRequest request) {
    // ... logic ...
    try {
        sendResponse(new LoginResponse(user));
    } catch (IOException e) {
        System.err.println("Failed to send login response");
    }
}

private void handleRegister(RegisterRequest request) {
    // ... logic ...
    try {
        sendResponse(new SuccessResponse("Register successful"));
    } catch (IOException e) {
        System.err.println("Failed to send register response");
    }
}

// ... Lặp lại cho các phương thức handle* khác ...
// handleCreateItem -> CreateItemResponse
// handleCreateAuction -> SuccessResponse
// handleGetAuctions -> GetAuctionsResponse
// handleWatchAuction -> SuccessResponse
// handlePlaceBid -> SuccessResponse

@Override
public void onBidPlaced(Long auctionId, Long bidderId, double newPrice) {
    if (!isWatching(auctionId)) return;
    try {
        sendResponse(new BidUpdateResponse(auctionId, bidderId, newPrice));
    } catch (IOException e) {
        auctionService.removeObserver(this);
    }
}
```

- [ ] **Bước 2: Cập nhật `Client.java`**
Refactor luồng lắng nghe và `handleResponse` để sử dụng `instanceof` trên các DTO cụ thể.

```java
// Trong Client.java
private void startListeningThread() {
    executor.submit(() -> {
        try {
            while (true) {
                Object obj = in.readObject();
                handleResponse(obj); // Truyền Object thô
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("\n[SYSTEM] DISCONNECTED FROM SERVER");
        }
    });
}

private void handleResponse(Object res) {
    if (responseListener != null) {
        responseListener.onResponseReceived(res); // Cập nhật interface ResponseListener
    } else {
        if (res instanceof BidUpdateResponse update) {
            System.out.println("\n[NOTIFICATION] Auction " + update.getAuctionId()
                    + " bid by User " + update.getBidderId() + " at price: $" + update.getNewPrice());
        } else if (res instanceof SuccessResponse success) {
            System.out.println("\n[SERVER]: " + success.message());
        } else if (res instanceof ErrorResponse error) {
            System.out.println("\n[SERVER ERROR]: " + error.message());
        } else {
            System.out.println("\n[SERVER]: Received " + res.getClass().getSimpleName());
        }
    }
}

public interface ResponseListener {
    void onResponseReceived(Object response); // Đổi thành Object
}
```

- [ ] **Bước 3: Xóa `Response.java`**
Chạy: `rm shared/src/main/java/com/auction/network/Response.java`

- [ ] **Bước 4: Kiểm tra biên dịch, Checkstyle và các bài test hiện có**
Chạy: `mvn clean compile`, `mvn checkstyle:check`, và `mvn test`

- [ ] **Bước 5: Commit P1**
```bash
git add server/src/main/java/ConnectedClient.java client/src/main/java/com/auction/client/Client.java shared/src/main/java/com/auction/network/Response.java
git commit -m "refactor: remove generic Response wrapper and use direct DTOs (P1)"
```
