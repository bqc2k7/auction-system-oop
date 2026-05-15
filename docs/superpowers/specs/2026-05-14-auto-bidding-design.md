# Thiết kế Tính năng Tự động Đấu giá (Auto-bidding)

Tài liệu này hướng dẫn chi tiết cách triển khai tính năng Auto-bidding (Proxy Bidding) cho hệ thống Auction System, cho phép người dùng đặt mức giá tối đa và hệ thống tự động nâng giá thay cho họ.

## 1. Kiến trúc Tổng quan

Tính năng này sẽ hoạt động dựa trên cơ chế **Event-driven**:
1. Người dùng gửi yêu cầu kích hoạt Auto-bid.
2. Server lưu trữ cấu hình Auto-bid.
3. Mỗi khi có một lượt đặt giá (Bid) mới thành công, Server sẽ kiểm tra và kích hoạt logic Auto-bid nếu cần.

## 2. Thay đổi tại Module `shared` (Data Models & DTOs)

### 2.1. Model: `AutoBid`
Lưu trữ thông tin cấu hình auto-bid của một người dùng cho một cuộc đấu giá.
- `userId`: Long
- `auctionId`: Long
- `maxAmount`: double

### 2.2. DTOs mới
- `SetAutoBidRequest`: Gửi từ Client lên Server để bật/cập nhật auto-bid.
- `AutoBidResponse`: Phản hồi từ Server về trạng thái auto-bid hiện tại.
- `OutbidNotification`: (Cần thiết cho Popup) Thông báo cho người dùng khi giá hiện tại vượt quá `maxAmount` của họ.

### 2.3. Utility: `BidIncrementUtil`
Lớp tiện ích tính toán mức tăng giá (Increment) dựa trên giá hiện tại.
```java
public class BidIncrementUtil {
    public static double calculateIncrement(double currentPrice) {
        if (currentPrice < 10) return 0.5;
        if (currentPrice < 50) return 1.0;
        if (currentPrice < 100) return 5.0;
        // ... team thảo luận thêm
        return 10.0;
    }
}
```

## 3. Thay đổi tại Module `server`

### 3.1. `AutoBidManager` (Singleton)
Quản lý danh sách các Auto-bid đang hoạt động trong bộ nhớ.
- `Map<Long, Map<Long, AutoBid>>`: Lưu theo `auctionId -> (userId -> AutoBid)`.
- Các phương thức: `addAutoBid()`, `getAutoBidsForAuction()`, `removeAutoBid()`.

### 3.2. Logic xử lý tại `AuctionServiceImpl`
Đây là "trái tim" của tính năng. Bạn cần sửa hàm `placeBid`:

```java
public void placeBid(Long auctionId, Long userId, double bidPrice) {
    // 1. Thực hiện đặt giá như bình thường (hiện tại đã có)
    // 2. SAU KHI đặt giá thành công, kích hoạt vòng lặp Auto-bid:
    checkAndTriggerAutoBids(auctionId, userId); 
}

private void checkAndTriggerAutoBids(Long auctionId, Long lastBidderId) {
    // Lấy danh sách những người đang bật Auto-bid cho auction này (loại trừ lastBidderId)
    // Với mỗi người (AutoBidder):
    //    - Tính toán giá mới = giá hiện tại + increment.
    //    - Nếu giá mới <= maxAmount của AutoBidder:
    //         - Tự động gọi lại placeBid() cho AutoBidder này.
    //    - Ngược lại (Vượt quá maxAmount):
    //         - Gửi thông báo "Outbid" về cho Client của AutoBidder (để hiện Popup).
}
```

## 4. Thay đổi tại Module `client` (Giao diện & Xử lý)

### 4.1. `DashboardController` / View
- Thêm một TextField để nhập "Max Price".
- Thêm nút "Enable Auto-bid".

### 4.2. Xử lý Popup
- Lắng nghe `OutbidNotification` từ Server.
- Khi nhận được, sử dụng `Platform.runLater()` để hiển thị `Alert` (JavaFX).
- Trong Alert, hỏi người dùng có muốn tiếp tục không. Nếu có, mở lại ô nhập Max Price mới.

## 5. Quy trình thực hiện đề xuất

1. **Bước 1:** Tạo các class trong module `shared` (`AutoBid`, các DTO).
2. **Bước 2:** Viết `AutoBidManager` trong module `server`.
3. **Bước 3:** Tích hợp `AutoBidManager` vào `AuctionServiceImpl` và xử lý logic tự động đặt giá.
4. **Bước 4:** Cập nhật `ConnectedClient` để nhận request từ UI.
5. **Bước 5:** Thiết kế UI trên Client và xử lý thông báo Popup.

---
*Lưu ý: Vì đây là hệ thống đa luồng, hãy chú ý sử dụng `synchronized` hoặc các Collection an toàn (như `ConcurrentHashMap`) khi xử lý danh sách Auto-bid.*
