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
}