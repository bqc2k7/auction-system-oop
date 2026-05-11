package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.Request;
import com.auction.network.RequestType;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class DashboardController {

  public static final int TIMEOUT_SECONDS = 10;
  // Header Controls
  @FXML private Label userInfoLabel;
  @FXML private Label userRoleLabel;
  @FXML private TextField searchField;
  @FXML private ComboBox<String> statusFilterComboBox;

  // Table Controls
  @FXML private TableView<?> auctionTable; // Thay ? bằng Model Class
  @FXML private TableColumn<?, String> idColumn;
  @FXML private TableColumn<?, String> nameColumn;
  @FXML private TableColumn<?, String> currentPriceColumn;
  @FXML private TableColumn<?, String> minStepColumn;
  @FXML private TableColumn<?, String> timeColumn;
  @FXML private TableColumn<?, String> statusColumn;
  @FXML private TableColumn<?, String> actionColumn;

  // Right Panel - Thông tin chung
  @FXML private Label detailProductName;
  @FXML private Label detailDescription;
  @FXML private Label startPriceLabel;
  @FXML private Label totalBidsLabel;

  // Right Panel - Phân quyền (Role Panels)
  @FXML private VBox bidderPanel;
  @FXML private VBox sellerPanel;
  @FXML private VBox adminPanel;

  // Các Control trong Bidder Panel
  @FXML private ListView<String> bidHistoryListView;
  @FXML private TextField bidAmountField;

  // Lưu thông tin user hiện tại
  private String currentUsername;
  private String currentRole;
  private Client client;

  @FXML
  public void initialize() {
    if (statusFilterComboBox != null) {
      statusFilterComboBox.getItems().addAll("Tất cả", "Đang diễn ra", "Chờ bắt đầu", "Đã kết thúc");
    }

    if (bidHistoryListView != null) {
      bidHistoryListView.getItems().addAll(
              "Người dùng A - 1.200.000đ",
              "Người dùng B - 1.100.000đ",
              "Người dùng C - 1.000.000đ"
      );
    }

    // Mặc định ẩn tất cả các panel khi mới load FXML
    hideAllPanels();

    // Lấy Client global từ MainApp
    this.client = MainApp.getGlobalClient();
  }

  /**
   * Hàm này cực kỳ quan trọng. Bạn sẽ gọi nó từ LoginController sau khi đăng nhập thành công
   * Ví dụ: dashboardController.setupUserContext("Nguyễn Văn A", "SELLER");
   */
  public void setupUserContext(String username, String role) {
    this.currentUsername = username;
    this.currentRole = role;

    userInfoLabel.setText("Xin chào, " + username + "!");
    userRoleLabel.setText("Vai trò: " + role);

    hideAllPanels();

    // Bật Panel tương ứng với Role
    if (role.equalsIgnoreCase("BIDDER")) {
      bidderPanel.setVisible(true);
      bidderPanel.setManaged(true);
    } else if (role.equalsIgnoreCase("SELLER")) {
      sellerPanel.setVisible(true);
      sellerPanel.setManaged(true);
    } else if (role.equalsIgnoreCase("ADMIN")) {
      adminPanel.setVisible(true);
      adminPanel.setManaged(true);
    }
  }

  private void hideAllPanels() {
    // setManaged(false) giúp JavaFX thu hồi không gian của component đó, tránh để lại khoảng trống
    if (bidderPanel != null) {
      bidderPanel.setVisible(false);
      bidderPanel.setManaged(false);
    }
    if (sellerPanel != null) {
      sellerPanel.setVisible(false);
      sellerPanel.setManaged(false);
    }
    if (adminPanel != null) {
      adminPanel.setVisible(false);
      adminPanel.setManaged(false);
    }
  }

  // ---- CÁC HÀM XỬ LÝ SỰ KIỆN NÚT BẤM ----

  @FXML
  private void handleLogout(ActionEvent event) {
    try {
      FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/login-view.fxml"));
      Parent root = loader.load();

      Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
      stage.setScene(new Scene(root));
      stage.setTitle("Auction System - Login");
      stage.show();
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  @FXML
  private void handleCreateItem(ActionEvent event) {
    System.out.println("Chuẩn bị gửi Request: CREATE_ITEM");
    if (client == null) {
      System.err.println("Lỗi: Client không khả dụng!");
      return;
    }

    // TODO: Mở popup cho Seller nhập thông tin sản phẩm mới
    // Ví dụ khi có dữ liệu:
    // Map<String, Object> itemData = new HashMap<>();
    // itemData.put("name", "Laptop Dell");
    // itemData.put("description", "Laptop cao cấp");
    // itemData.put("category", "ELECTRONICS");
    // itemData.put("price", 15000000);
    // client.sendRequest(
    //   new Request(RequestType.CREATE_ITEM, itemData),
    //   response -> {
    //     Platform.runLater(() -> {
    //       if (response.isSuccess()) {
    //         System.out.println("✓ Tạo sản phẩm thành công!");
    //       } else {
    //         System.err.println("✗ Lỗi: " + response.getMessage());
    //       }
    //     });
    //   }
    // );
  }

  @FXML
  private void handleCreateAuction(ActionEvent event) {
    System.out.println("Chuẩn bị gửi Request: CREATE_AUCTION");
    if (client == null) {
      System.err.println("Lỗi: Client không khả dụng!");
      return;
    }

    // TODO: Xử lý tạo phiên đấu giá
    // Ví dụ khi có dữ liệu:
    // Map<String, Object> auctionData = new HashMap<>();
    // auctionData.put("itemId", 1);
    // auctionData.put("startPrice", 10000000);
    // auctionData.put("minStep", 500000);
    // auctionData.put("duration", 3600); // 1 giờ
    // client.sendRequest(
    //   new Request(RequestType.CREATE_AUCTION, auctionData),
    //   response -> {
    //     Platform.runLater(() -> {
    //       if (response.isSuccess()) {
    //         System.out.println("✓ Tạo phiên đấu giá thành công!");
    //       } else {
    //         System.err.println("✗ Lỗi: " + response.getMessage());
    //       }
    //     });
    //   }
    // );
  }

  @FXML
  private void handlePlaceBid(ActionEvent event) {
    String bidAmount = bidAmountField.getText().trim();

    if (bidAmount.isEmpty()) {
      System.out.println("Vui lòng nhập số tiền!");
      return;
    }

    if (client == null) {
      System.err.println("Lỗi: Client không khả dụng!");
      return;
    }

    try {
      double amount = Double.parseDouble(bidAmount);
      System.out.println("Chuẩn bị gửi Request: PLACE_BID với giá: " + amount);

      // Gửi Request PLACE_BID đến Server
      Map<String, Object> bidData = new HashMap<>();
      bidData.put("auctionId", 1); // TODO: Lấy từ item đã chọn
      bidData.put("bidder", currentUsername);
      bidData.put("amount", amount);

      client.sendRequestWithTimeout(
        new Request(RequestType.PLACE_BID, bidData),
        response -> {
          Platform.runLater(() -> {
            if (response.isSuccess()) {
              System.out.println("✓ Đặt giá thành công!");
              bidAmountField.clear();
            } else {
              System.err.println("✗ Lỗi: " + response.getMessage());
            }
          });
        },
              TIMEOUT_SECONDS // Timeout 10 giây
      );

    } catch (NumberFormatException e) {
      System.err.println("Giá không hợp lệ!");
    }
  }

  @FXML
  private void handleDeleteAuction(ActionEvent event) {
    System.out.println("Admin thực hiện: Xóa phiên đấu giá");
    if (client == null) {
      System.err.println("Lỗi: Client không khả dụng!");
      return;
    }

    // TODO: Xóa phiên đấu giá
    // Map<String, Object> deleteData = new HashMap<>();
    // deleteData.put("auctionId", 1); // TODO: Lấy từ item đã chọn
    // client.sendRequest(
    //   new Request(RequestType.DELETE_AUCTION, deleteData),
    //   response -> {
    //     Platform.runLater(() -> {
    //       if (response.isSuccess()) {
    //         System.out.println("✓ Xóa phiên đấu giá thành công!");
    //       } else {
    //         System.err.println("✗ Lỗi: " + response.getMessage());
    //       }
    //     });
    //   }
    // );
  }

  @FXML
  private void handleSearch(ActionEvent event) {
    String searchQuery = searchField.getText().trim();
    if (searchQuery.isEmpty()) {
      System.out.println("Vui lòng nhập từ khóa tìm kiếm!");
      return;
    }

    if (client == null) {
      System.err.println("Lỗi: Client không khả dụng!");
      return;
    }

    System.out.println("Tìm kiếm sản phẩm: " + searchQuery);

    // Gửi Request GET_AUCTIONS đến Server với keyword tìm kiếm
    client.sendRequestWithTimeout(
      new Request(RequestType.GET_AUCTIONS, searchQuery),
      response -> {
        Platform.runLater(() -> {
          if (response.isSuccess()) {
            System.out.println("✓ Tìm kiếm thành công!");
            // TODO: Cập nhật TableView với dữ liệu từ response.getData()
          } else {
            System.err.println("✗ Lỗi tìm kiếm: " + response.getMessage());
          }
        });
      },
            TIMEOUT_SECONDS // Timeout 10 giây
    );
  }
}