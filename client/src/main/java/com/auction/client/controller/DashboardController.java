package com.auction.client.controller;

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

public class DashboardController {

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
  }

  /**
   * Hàm này cực kỳ quan trọng. Bạn sẽ gọi nó từ LoginController sau khi đăng nhập thành công
   * Ví dụ: dashboardController.setupUserContext("Nguyễn Văn A", "SELLER");
   */
  public void setupUserContext(String username, String role) {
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
    // TODO: Mở popup cho Seller nhập thông tin sản phẩm mới
  }

  @FXML
  private void handleCreateAuction(ActionEvent event) {
    System.out.println("Chuẩn bị gửi Request: CREATE_AUCTION");
    // TODO: Xử lý tạo phiên đấu giá
  }

  @FXML
  private void handlePlaceBid(ActionEvent event) {
    System.out.println("Chuẩn bị gửi Request: PLACE_BID với giá: " + bidAmountField.getText());
  }

  @FXML
  private void handleDeleteAuction(ActionEvent event) {
    System.out.println("Admin thực hiện: Xóa phiên đấu giá");
  }
}