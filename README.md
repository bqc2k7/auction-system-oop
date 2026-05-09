[![Java CI — Build, Test & Checkstyle](https://github.com/bqc2k7/auction-system-oop/actions/workflows/build.yml/badge.svg)](https://github.com/bqc2k7/auction-system-oop/actions/workflows/build.yml)
# Hệ thống Đấu giá trực tuyến (Online Auction System)
> Dự án bài tập lớn môn Lập trình nâng cao (IT3100) - Nhóm 4. Hệ thống đấu giá thời gian thực sử dụng kiến trúc Client-Server với giao diện JavaFX.

## Mô tả bài toán
Hệ thống cho phép nhiều người dùng (Bidders) tham gia đặt giá cho các sản phẩm từ người bán (Sellers) trong thời gian thực. Hệ thống đảm bảo tính công bằng thông qua việc kiểm tra tính hợp lệ của giá đặt, tự động cập nhật trạng thái phiên đấu giá và xác định người thắng cuộc khi kết thúc. Dữ liệu được lưu trữ bền vững thông qua cơ chế Serialization của Java.

## Công nghệ & Môi trường
*   **Ngôn ngữ:** Java 17
*   **Giao diện:** JavaFX 17 + FXML (mô hình MVC)
*   **Giao tiếp:** TCP/IP Socket (Multi-client với Threading)
*   **Quản lý dự án:** Maven (Multi-module)
*   **Kiểm thử:** JUnit 5 (Fake Repository Pattern)
*   **CI/CD:** GitHub Actions (Build, Test, Checkstyle)
*   **Hệ điều hành:** Hỗ trợ Windows, Linux, macOS.

## Yêu cầu cài đặt
*   **JDK:** 17 trở lên
*   **Maven:** 3.8.x trở lên
*   **Cổng kết nối:** Mặc định sử dụng cổng `3080` (Cần đảm bảo cổng này không bị tường lửa chặn).

## Cấu trúc thư mục
Dự án được chia thành 3 module chính:

```text
auction-system/
├── shared/ (Chứa code dùng chung cho cả Client và Server)
│   ├── src/main/java/com/auction/
│   │   ├── model/         # User (Admin, Bidder, Seller), Item, Auction, Bid
│   │   ├── network/       # Request, Response, RequestType
│   │   ├── exception/     # AuctionClosedException, InvalidBidException...
│   │   └── util/          # AppConstant (Đường dẫn file, hằng số)
├── server/ (Logic xử lý phía Server)
│   ├── src/main/java/
│   │   ├── AuctionServer.java     # Entry point khởi động Server
│   │   ├── ConnectedClient.java   # Xử lý luồng cho từng Client kết nối
│   │   └── com/auction/server/
│   │       ├── service/    # AuctionServiceImpl, UserServiceImpl, ItemServiceImpl
│   │       ├── manager/    # AuctionManager (Singleton quản lý RAM)
│   │       ├── repository/ # Lưu trữ dữ liệu Object (.dat)
│   │       └── factory/    # ItemCreator (Factory Method Pattern)
├── client/ (Giao diện người dùng JavaFX)
│   ├── src/main/java/com/auction/client/
│   │   ├── Launcher.java   # Khởi chạy ứng dụng (tránh lỗi đồ họa)
│   │   ├── MainApp.java    # JavaFX Application
│   │   ├── Client.java     # Xử lý kết nối Socket phía Client
│   │   └── controller/     # LoginController, DashboardController...
│   └── src/main/resources/com/auction/client/view/  # File FXML
