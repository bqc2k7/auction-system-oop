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
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.io.IOException;

public class DashboardController {

  // Header Controls
  @FXML
  private Label userInfoLabel;
  @FXML
  private Label userRoleLabel;
  @FXML
  private TextField searchField;
  @FXML
  private ComboBox<String> statusFilterComboBox;

  // Table Controls
  @FXML
  private TableView<?> auctionTable; // Thay ? bằng Model Class sau này
  @FXML
  private TableColumn<?, String> idColumn;
  @FXML
  private TableColumn<?, String> nameColumn;
  @FXML
  private TableColumn<?, String> currentPriceColumn;
  @FXML
  private TableColumn<?, String> minStepColumn;
  @FXML
  private TableColumn<?, String> timeColumn;
  @FXML
  private TableColumn<?, String> statusColumn;
  @FXML
  private TableColumn<?, String> actionColumn;

  // Right Panel Controls
  @FXML
  private Label detailProductName;
  @FXML
  private Label detailDescription;
  @FXML
  private Label startPriceLabel;
  @FXML
  private Label totalBidsLabel;
  @FXML
  private ListView<String> bidHistoryListView;
  @FXML
  private TextField bidAmountField;
  @FXML
  private TextField maxPriceField;

  @FXML
  public void initialize() {
    // Khởi tạo các giá trị mẫu cho ComboBox
    if (statusFilterComboBox != null) {
      statusFilterComboBox.getItems().addAll("Tất cả", "Đang diễn ra", "Chờ bắt đầu", "Đã kết thúc");
    }

    // Thêm vài dòng lịch sử giả lập
    if (bidHistoryListView != null) {
      bidHistoryListView.getItems().addAll(
          "Người dùng A - 1.200.000đ",
          "Người dùng B - 1.100.000đ",
          "Người dùng C - 1.000.000đ"
      );
    }
  }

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
  private void onAutoBidClicked() {
    try {
        double maxPrice = Double.parseDouble(maxPriceField.getText());
        // TODO: Lấy ID của cuộc đấu giá đang xem hiện tại. Giả sử biến đó là currentAuctionId.
        // Long currentAuctionId = currentAuction.getId();
        
        System.out.println("Chuẩn bị gửi SetAutoBidRequest với Max Price: " + maxPrice);
        // TODO: Gửi request thông qua đối tượng Client
        // client.sendRequest(new SetAutoBidRequest(currentAuctionId, maxPrice));
        
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thành công");
        alert.setHeaderText(null);
        alert.setContentText("Đã gửi yêu cầu Auto-bid với giá tối đa: " + maxPrice);
        alert.showAndWait();
        
    } catch (NumberFormatException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText("Sai định dạng");
        alert.setContentText("Vui lòng nhập một số hợp lệ cho giá tối đa.");
        alert.showAndWait();
    }
  }

  // Hàm này sẽ được gọi từ luồng nhận Network khi có gói tin AutoBidOutbidResponse
  public void handleAutoBidOutbidResponse(double currentPrice) {
      Platform.runLater(() -> {
          Alert alert = new Alert(Alert.AlertType.WARNING);
          alert.setTitle("Thông báo Auto-bid");
          alert.setHeaderText("Đã có người trả giá cao hơn!");
          alert.setContentText("Giá hiện tại (" + currentPrice + ") đã vượt qua mức giá tối đa bạn cài đặt. Bạn có muốn đặt lại Auto-bid không?");
          
          alert.showAndWait().ifPresent(response -> {
              if (response == ButtonType.OK) {
                  maxPriceField.requestFocus();
              }
          });
      });
  }
}