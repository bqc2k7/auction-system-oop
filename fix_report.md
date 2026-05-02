# Báo cáo Fix — BankSystem Review Tuần 8+9

**Ngày fix:** 2026-05-02
**Người thực hiện:** Codex (tự động)

---

## ĐÃ FIX HOÀN TOÀN

| # | Task | File đã sửa | Mô tả thay đổi |
|---|------|-------------|----------------|
| 1 | Activate Checkstyle plugin | `pom.xml` (root) | Thêm `<plugins>` ngoài `<pluginManagement>` để kích hoạt Checkstyle ở phase `validate` |
| 2 | Thêm javafx-maven-plugin | `client/pom.xml` | Thêm `org.openjfx:javafx-maven-plugin:0.0.8` để hỗ trợ `mvn javafx:run` |
| 3 | Đổi thứ tự CI/CD | `.github/workflows/build.yml` | Chuyển bước Checkstyle lên trước `mvn test` |
| 4 | Fix race condition BeforeEach | `AuctionTest.java` | Đổi `startTime = now()` → `now().minusMinutes(5)` |
| 5 | Bổ sung assert happy path | `AuctionServiceTest.java` | Thêm 3 assert vào `testPlaceBid_Success()`: size bid list, amount, highest/current price qua max bid amount |

---

## FIX MỘT PHẦN (cần thêm tác động thủ công)

| # | Task | File test đã sửa | File cần sửa thêm (ngoài phạm vi) | Hành động cần làm thủ công |
|---|------|-----------------|-----------------------------------|---------------------------|
| 6 | Reset AuctionManager Singleton | `AuctionServiceTest.java` — đã thêm `@AfterEach tearDown()` gọi `AuctionManager.getInstance().reset()` | `AuctionManager.java` | Cần thêm method sau vào `AuctionManager.java`: |

```java
// Thêm vào AuctionManager.java
public void reset() {
    activeAuctions.clear();
}
```

> ⚠️ Nếu không thêm method `reset()` vào `AuctionManager.java`, test sẽ compile error vì method không tồn tại.

---

## KHÔNG FIX (ngoài phạm vi + cần xử lý ở nơi khác)

| # | Vấn đề | Lý do không fix | Gợi ý |
|---|--------|-----------------|-------|
| A | `AvoidStarImport` trong `AuctionManager.java` (dòng 6: `import java.util.*`) | File source không thuộc phần test/pom của Chung | Yêu cầu người phụ trách `AuctionManager.java` sửa thành `import java.util.Map; import java.util.concurrent.ConcurrentHashMap;` |
| B | `WhitespaceAfter` vi phạm trong `AuctionServiceImpl.java` | File source ngoài phạm vi | Người phụ trách sửa `try{` → `try {` và `} catch (Exception e){` → `} catch (Exception e) {` |
| C | Thiếu test cho `createAuction`, `closeAuction`, login | Cần thiết kế thêm, không phải fix lỗi đơn giản | Thêm test mới trong task sau |
| D | Thiếu bảo vệ branch `dev-frontend` trong `build.yml` | Không rõ branch này có tồn tại không | Nếu nhóm dùng branch `dev-frontend`, thêm vào trigger trong `build.yml` |

---

## CHECKLIST TRƯỚC KHI COMMIT

- [x] Root `pom.xml`: có `<plugins>` ngoài `<pluginManagement>` chứa Checkstyle execution
- [x] `client/pom.xml`: có `javafx-maven-plugin`
- [x] `build.yml`: Checkstyle step nằm trước `mvn test` step
- [x] `AuctionTest.java`: `startTime` dùng `minusMinutes(5)` hoặc tương đương
- [x] `AuctionServiceTest.java`: `testPlaceBid_Success()` có đủ 4 assert
- [x] `AuctionServiceTest.java`: có `@AfterEach tearDown()` gọi `reset()`
- [x] `fix_report.md` được tạo và điền đầy đủ
- [x] Không có file source nào ngoài test được chỉnh sửa
