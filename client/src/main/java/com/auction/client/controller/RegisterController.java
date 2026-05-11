package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.Bidder;
import com.auction.model.Seller;
import com.auction.model.User;
import com.auction.network.Request;
import com.auction.network.RequestType;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.IOException;

public class RegisterController {

  public static final int TIMEOUT_SECONDS = 10;
  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private PasswordField confirmPasswordField;
  @FXML private ComboBox<String> roleComboBox;
  @FXML private Label messageLabel;
  @FXML private Button registerButton;
  @FXML private Button backButton;

  @FXML
  public void initialize() {
    // Chỉ cho phép chọn 2 role này
    if (roleComboBox != null) {
      roleComboBox.getItems().addAll("Seller", "Bidder");
      roleComboBox.setValue("Bidder"); // Đặt mặc định là Bidder
    }
  }

  @FXML
  private void handleRegister(ActionEvent event) {
    String username = usernameField.getText();
    String password = passwordField.getText();
    String confirmPassword = confirmPasswordField.getText();
    String role = roleComboBox.getValue();

    // Logic kiểm tra cơ bản
    if (username.isEmpty() || password.isEmpty() || role == null) {
      messageLabel.setTextFill(Color.RED);
      messageLabel.setText("Vui lòng nhập đầy đủ thông tin!");
    } else if (!password.equals(confirmPassword)) {
      messageLabel.setTextFill(Color.RED);
      messageLabel.setText("Mật khẩu xác nhận không khớp!");
    } else {
      Client client = MainApp.getGlobalClient();
      if (client == null || !client.isConnected()) {
        messageLabel.setTextFill(Color.RED);
        messageLabel.setText("Lỗi kết nối! Server không khả dụng. Vui lòng khởi động Server trước.");
        return;
      }

      // Disable button khi đang chờ response
      registerButton.setDisable(true);
      backButton.setDisable(true);
      messageLabel.setTextFill(Color.BLACK);
      messageLabel.setText("Đang đăng ký...");

      // Gửi Request REGISTER đến Server
      // Server expect: User object (Bidder hoặc Seller)
      User newUser;
      if ("SELLER".equalsIgnoreCase(role)) {
        newUser = new Seller(username, password, username + "@auction.com", "Default Address");
      } else {
        newUser = new Bidder(username, password, username + "@auction.com", "Default Address");
      }

      client.sendRequestWithTimeout(
        new Request(RequestType.REGISTER, newUser),
        response -> {
          Platform.runLater(() -> {
            registerButton.setDisable(false);
            backButton.setDisable(false);

            if (response.isSuccess()) {
              messageLabel.setTextFill(Color.GREEN);
              messageLabel.setText("Đăng ký thành công! Hãy ấn Quay lại để đăng nhập.");
              System.out.println("Đã đăng ký User: " + username + " | Role: " + role.toUpperCase());
            } else {
              messageLabel.setTextFill(Color.RED);
              messageLabel.setText(response.getMessage());
            }
          });
        },
              TIMEOUT_SECONDS // Timeout 10 giây
      );
    }
  }

  @FXML
  private void handleBackToLogin(ActionEvent event) {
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