[![Java CI — Build, Test & Checkstyle](https://github.com/bqc2k7/auction-system-oop/actions/workflows/build.yml/badge.svg)](https://github.com/bqc2k7/auction-system-oop/actions/workflows/build.yml)

# Hệ thống Đấu giá trực tuyến (Online Auction System)
> Dự án bài tập lớn môn Lập trình nâng cao (IT3100) - Nhóm 4. Hệ thống đấu giá thời gian thực sử dụng kiến trúc Client-Server với giao diện JavaFX.

## 📝 1. Mô tả bài toán và Phạm vi hệ thống

### Mô tả bài toán
Hệ thống cho phép nhiều người dùng (Bidders) tham gia đặt giá cho các sản phẩm từ người bán (Sellers) trong thời gian thực. Hệ thống đảm bảo tính công bằng thông qua việc tự động hóa kiểm tra tính hợp lệ của giá đặt, cập nhật trạng thái phiên đấu giá liên tục từng giây và xác định chính xác người thắng cuộc khi kết thúc. Dữ liệu được lưu trữ bền vững thông qua cơ chế Java Object Serialization.

### Phạm vi hệ thống
*   **Mô hình hoạt động:** Kiến trúc Client-Server qua kết nối TCP/IP Socket, hỗ trợ đa kết nối đồng thời (Multi-client với Threading).
*   **Phân quyền người dùng (Role-based):**
    *   **Admin:** Quản trị toàn bộ hệ thống, điều phối, cập nhật hoặc hủy bỏ các phiên đấu giá.
    *   **Seller:** Đăng bán, quản lý thông tin các mặt hàng sở hữu và tạo lập các phiên đấu giá tương ứng.
    *   **Bidder:** Xem thông tin, theo dõi diễn biến và tham gia đặt giá trực tiếp cho các sản phẩm.
*   **Danh mục sản phẩm:** Phân loại sản phẩm linh hoạt bao gồm Tranh ảnh nghệ thuật (Art), Đồ điện tử (Electronics) và Phương tiện giao thông (Vehicle).

---

## 🛠️ 2. Công nghệ, Môi trường & Yêu cầu cài đặt

### Công nghệ sử dụng
*   **Ngôn ngữ:** Java 17
*   **Giao diện người dùng:** JavaFX 17 + FXML (áp dụng mô hình MVC)
*   **Giao tiếp mạng:** TCP/IP Socket (Đa luồng Threading + Observer Pattern)
*   **Quản lý dự án & Build tool:** Maven (Cấu trúc Multi-module)
*   **Kiểm thử:** JUnit 5 (áp dụng Fake Repository Pattern)
*   **Phân tích Coverage:** JaCoCo Plugin
*   **Tiêu chuẩn Code:** Checkstyle (Quy chuẩn Google Java Style)

### Môi trường chạy và Yêu cầu cài đặt
*   **Hệ điều hành:** Windows, Linux, macOS.
*   **Java Development Kit (JDK):** Phiên bản 17 trở lên.
*   **Apache Maven:** Phiên bản 3.8.x trở lên.
*   **Cổng kết nối:** Hệ thống mặc định sử dụng cổng `3080`.
    > [!IMPORTANT]
    > Vui lòng đảm bảo cổng `3080` đang rảnh và không bị chặn bởi tường lửa (Firewall) trước khi chạy Server.

---

## 📂 3. Cấu trúc thư mục và Modules chính

Dự án được cấu trúc thành 3 module Maven độc lập:

```text
auction-system/
├── shared/                  # Code dùng chung cho cả Client và Server
│   ├── src/main/java/com/auction/
│   │   ├── model/           # User (Admin, Bidder, Seller), Item (Art, Electronics, Vehicle), Auction, Bid, AutoBid
│   │   ├── network/dto/     # Các đối tượng DTO truyền nhận dữ liệu qua Socket
│   │   ├── exception/       # Các ngoại lệ nghiệp vụ (InvalidBidException, AuctionClosedException...)
│   │   └── util/            # AppConstant (Hằng số hệ thống), BidIncrementUtil (Xử lý bước giá)
├── server/                  # Logic xử lý và quản trị phía Server
│   ├── src/main/java/
│   │   ├── AuctionServer.java     # Entry point khởi động Server
│   │   ├── ConnectedClient.java   # Tiếp nhận và xử lý kết nối cho từng client (Luồng riêng)
│   │   └── com/auction/server/
│   │       ├── service/     # Lớp nghiệp vụ (AuctionServiceImpl, UserServiceImpl, ItemServiceImpl)
│   │       ├── manager/     # Quản lý dữ liệu trong bộ nhớ (AuctionManager, AutoBidManager)
│   │       ├── repository/  # Đọc/ghi dữ liệu bền vững (.dat) qua Object Serialization
│   │       ├── factory/     # Khởi tạo các loại Item (Art, Electronics, Vehicle) dùng Factory Method
│   │       ├── util/        # PasswordUtil (Mã hóa mật khẩu SHA-256)
│   │       └── validator/   # Kiểm tra tính hợp lệ dữ liệu đầu vào (Auction, Item, User Validator)
├── client/                  # Giao diện người dùng JavaFX (Client)
│   ├── src/main/java/com/auction/client/
│   │   ├── Launcher.java    # Khởi chạy ứng dụng (tránh các xung đột đồ họa JavaFX)
│   │   ├── MainApp.java     # Cấu hình JavaFX Application & Client Socket Global
│   │   ├── Client.java      # Thành phần client chính xử lý kết nối/giao tiếp với server
│   │   ├── SceneNavigator.java  # Quản lý chuyển đổi màn hình giao diện
│   │   ├── MoneyFormatter.java  # Hỗ trợ định dạng hiển thị tiền tệ
│   │   ├── AuctionDisplayIds.java # Định nghĩa các ID hiển thị bảng
│   │   ├── controller/      # Các Controller điều khiển giao diện chính
│   │   │   ├── LoginController.java, RegisterController.java, DashboardController.java...
│   │   │   ├── dashboard/   # Gói bổ trợ cho màn hình Dashboard chính (Tab, Context, Capabilities)
│   │   │   │   └── viewmodel/ # Các lớp ViewModel hỗ trợ hiển thị dữ liệu bảng và chi tiết
│   │   │   └── subview/     # Các Controller cho các màn hình con (Tab View quản lý, danh sách)
│   │   └── ui/              # Tiện ích giao diện (DialogStyleUtil thiết lập phong cách cửa sổ)
│   └── src/main/resources/com/auction/client/view/  # Các file tài nguyên FXML và CSS styling
│       ├── styles/          # File CSS định dạng giao diện (auth.css, dashboard.css)
│       └── subview/         # File FXML của các màn hình con (quản lý, đấu giá, lịch sử)
```

---

## 📦 4. Vị trí các file sản phẩm (.jar)

Sau khi tiến hành đóng gói dự án thông qua Maven, các file `.jar` chạy độc lập sẽ được sinh ra tại thư mục `target` của từng module tương ứng:

*   **Server JAR:** `server/target/server.jar` (Được build dưới dạng *Fat/Shade JAR* chứa đầy đủ tất cả thư viện phụ thuộc).
*   **Client JAR:** `client/target/client.jar` (Được build dưới dạng *Fat/Shade JAR* chứa đầy đủ các thư viện JavaFX cần thiết).

---

## 🚀 5. Hướng dẫn xây dựng và Chạy hệ thống

Hệ thống hỗ trợ khởi chạy theo một trong hai cách dưới đây tùy thuộc vào nhu cầu kiểm thử:

---

### CÁCH 1: CHẠY TRỰC TIẾP TỪ FILE JAR ĐÓNG GÓI SẴN (Không cần clone code)

Nếu bạn chỉ muốn chạy thử ứng dụng mà không cần clone toàn bộ mã nguồn và biên dịch thủ công, hãy tải các file chạy đã được đóng gói sẵn từ mục **Releases**:

1.  **Chuẩn bị:** Tải 2 file `server.jar` và `client.jar` từ [GitHub Releases](https://github.com/bqc2k7/auction-system-oop/releases) và lưu vào cùng một thư mục trên máy tính của bạn.
2.  **Khởi động Server:** Mở một cửa sổ Terminal (cmd/PowerShell) tại thư mục chứa 2 file `.jar` đó và chạy lệnh:
    ```bash
    java -jar server.jar
    ```
3.  **Khởi động Client:** **Mở thêm một cửa sổ Terminal mới** tại thư mục đó và chạy lệnh:
    ```bash
    java -jar client.jar
    ```
    *(Nếu muốn chạy giả lập nhiều Client tham gia đấu giá cùng lúc, bạn chỉ cần mở thêm các terminal mới tại cùng thư mục và lặp lại lệnh khởi chạy client ở trên).*

---

### CÁCH 2: CHẠY TỪ MÃ NGUỒN (Clone & Tự biên dịch)

#### Bước 1: Biên dịch và Đóng gói dự án
Mở terminal tại thư mục root của dự án (nơi chứa file `pom.xml`) và chạy lệnh sau để build ra các file executable fat JAR:
```bash
mvn package -DskipTests
```
*(Nếu muốn chạy đầy đủ checkstyle và test, chỉ cần chạy lệnh `mvn package`)*

#### Kiểm thử và Xem độ bao phủ trực tiếp trên Terminal (Test Coverage với JaCoCo)

*   **Bước 1: Chạy test để thu thập dữ liệu độ bao phủ**
    ```bash
    mvn verify
    ```
    *(Lưu ý: Nếu gặp lỗi thư mục target bị khóa bởi các ứng dụng hoặc tiến trình khác trên Windows khi dùng `mvn clean verify`, chỉ cần sử dụng lệnh `mvn verify` ở trên).*

*   **Bước 2: Hiển thị kết quả độ bao phủ**
    > [!IMPORTANT]
    > Lệnh thống kê dưới đây sử dụng cú pháp đặc thù của PowerShell để đọc và phân tích dữ liệu CSV. Do đó,  **bắt buộc phải sử dụng cửa sổ terminal PowerShell** (không chạy được trên Command Prompt - cmd hay Git Bash):
    ```powershell
    $globalMiss = 0; $globalCov = 0; Get-ChildItem -Filter jacoco.csv -Recurse | Where-Object { $_.Directory.Name -eq 'jacoco' } | ForEach-Object { $lines = Import-Csv $_.FullName; $miss = ($lines | Measure-Object -Property LINE_MISSED -Sum).Sum; $cov = ($lines | Measure-Object -Property LINE_COVERED -Sum).Sum; $tot = $miss + $cov; if ($tot -gt 0) { $pct = [math]::Round(($cov / $tot) * 100, 2); Write-Output "$($_.Directory.Parent.Parent.Parent.Name) Module Coverage: $pct% ($cov/$tot lines)"; $globalMiss += $miss; $globalCov += $cov } }; $globalTot = $globalMiss + $globalCov; if ($globalTot -gt 0) { $globalPct = [math]::Round(($globalCov / $globalTot) * 100, 2); Write-Output "----------------------------------------"; Write-Output "TOTAL PROJECT COVERAGE: $globalPct% ($globalCov/$globalTot lines)" }
    ```

    **Kết quả hiển thị trên Terminal sẽ tương tự như sau:**
    ```text
    client Module Coverage: 44.63% (1080/2420 lines)
    server Module Coverage: 84.00% (1003/1194 lines)
    shared Module Coverage: 88.58% (411/464 lines)
    ----------------------------------------
    TOTAL PROJECT COVERAGE: 61.16% (2494/4078 lines)
    ```

#### Bước 2: Khởi động Server (Bắt buộc chạy trước)
Để khởi chạy Server nhận kết nối:
```bash
java -jar server/target/server.jar
```

#### Bước 3: Khởi động Client
> [!NOTE]
> Khi Server khởi động, tiến trình của nó sẽ chạy liên tục để lắng nghe kết nối và chiếm dụng (block) cửa sổ terminal hiện tại. Do đó, bạn **phải mở một cửa sổ Terminal (Command Prompt / PowerShell) mới**, cd tới thư mục root chứa pom.xml, rồi mới thực hiện lệnh chạy Client.

Sau khi Server đã khởi động thành công và hiển thị thông báo `Auction Server Is Ready At Port: 3080`:
Khởi chạy client bằng lệnh:
```bash
java -jar client/target/client.jar
```

> [!TIP]
> **Cách chạy nhiều Client đồng thời (để test concurrency/bidding):**
> Bạn chỉ cần mở các cửa sổ Terminal mới (cmd/powershell/bash) độc lập, sau đó di chuyển đến thư mục dự án và chạy lại lệnh khởi động client ở trên cho mỗi cửa sổ:
> ```bash
> java -jar client/target/client.jar
> ```

---

## 📈 6. Danh sách chức năng đã hoàn thành

### Hệ thống & Server
- [x] Kiến trúc TCP/IP Socket đa luồng (Multi-client Threading), tối ưu hóa luồng giao tiếp.
- [x] Mã hóa/Bảo mật: Cơ chế băm mật khẩu tài khoản bằng **SHA-256** tại server.
- [x] Cơ chế quản lý phiên đăng nhập: Chặn đăng nhập đồng thời một tài khoản trên nhiều thiết bị (Single Session).
- [x] Tự động cập nhật trạng thái phiên đấu giá theo thời gian thực (định kỳ mỗi giây).
- [x] Lưu trữ bền vững: Tự động lưu/tải dữ liệu bền vững xuống các file `users.dat`, `items.dat`, `auctions.dat` sử dụng Java Serialization.
- [x] Real-time Push (Observer Pattern): Tự động đẩy thông tin cập nhật giá thầu hoặc trạng thái phiên đến toàn bộ clients.
- [x] Cơ chế chống bắn tỉa phút chót (Anti-sniping): Tự động gia hạn thời gian kết thúc của phiên đấu giá khi có lượt đặt giá mới xuất hiện ở thời điểm cận kề kết thúc.
- [x] Đồ thị theo dõi lịch sử giá trực quan của sản phẩm dành cho mọi vai trò người dùng (Admin, Seller, Bidder).

### Chức năng Người bán (Seller)
- [x] Đăng ký / Đăng nhập tài khoản với vai trò Seller.
- [x] Quản lý mặt hàng (Item): Thêm mới, cập nhật, xóa sản phẩm thuộc 3 danh mục khác nhau.
- [x] Quản lý phiên đấu giá (Auction):
    - Tạo phiên đấu giá cho sản phẩm do mình sở hữu (quy định thời gian bắt đầu, kết thúc và bước nhảy tối thiểu).
    - Cập nhật thông tin hoặc xóa phiên đấu giá (chỉ áp dụng đối với các phiên chưa bắt đầu - trạng thái `OPEN`).

### Chức năng Người mua (Bidder)
- [x] Đăng ký / Đăng nhập tài khoản với vai trò Bidder.
- [x] Xem danh sách các phiên đấu giá trực quan dạng bảng với đầy đủ thông tin thời gian thực.
- [x] Lọc danh sách phiên đấu giá theo trạng thái (`OPEN`, `RUNNING`, `FINISHED`, `CANCELED`, `PAID`) và tìm kiếm sản phẩm.
- [x] Tham gia đặt giá (Place Bid) thời gian thực cho phiên đang chạy (hệ thống tự kiểm tra tính hợp lệ giá bid).
- [x] Tự động đặt giá (Auto-bidding): Cho phép thiết lập mức giới hạn tối đa để hệ thống tự động nâng giá thông minh.
- [x] Tự động cập nhật bảng lịch sử trả giá của phiên đấu giá đang xem khi có người mua khác đặt giá.
- [x] Xác định người thắng cuộc khi kết thúc phiên đấu giá và thực hiện thanh toán.

### Chức năng Quản trị viên (Admin)
- [x] Xem toàn bộ thông tin người dùng, hàng hóa và các phiên đấu giá trên hệ thống.
- [x] Tạo mới, sửa đổi thông tin hoặc xóa bỏ các phiên đấu giá của bất kỳ sản phẩm nào.

---

## 🔗 7. Tài liệu báo cáo & Demo

*   **Báo cáo dự án (PDF):** [Đang cập nhật - Nhấp để xem báo cáo]() *(Nhóm tự bổ sung link sau)*
*   **Video chạy thử nghiệm Demo:** [Đang cập nhật - Nhấp để xem video]() *(Nhóm tự bổ sung link sau)*
