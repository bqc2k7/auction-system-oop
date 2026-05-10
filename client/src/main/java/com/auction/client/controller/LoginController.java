package com.auction.client.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private Label messageLabel;

  // GIẢ LẬP DATABASE (HashMap trên RAM)
  public static Map<String, String> userPasswords = new HashMap<>();
  public static Map<String, String> userRoles = new HashMap<>();

  static {
    // Khởi tạo sẵn tài khoản Admin, không cho ai đăng ký thêm
    userPasswords.put("admin", "123");
    userRoles.put("admin", "ADMIN");
  }

  @FXML
  private void handleLogin(ActionEvent event) {
    String username = usernameField.getText();
    String password = passwordField.getText();

    if (username.isEmpty() || password.isEmpty()) {
      messageLabel.setText("Vui lòng nhập đầy đủ tài khoản và mật khẩu!");
      return;
    }

    // KIỂM TRA ĐĂNG NHẬP VỚI DATABASE ẢO
    // Sau này bạn sẽ thay bằng: client.send(new Request(RequestType.LOGIN, ...))
    if (userPasswords.containsKey(username) && userPasswords.get(username).equals(password)) {

      String role = userRoles.get(username); // Lấy role từ DB ảo

      try {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/dashboard-view.fxml"));
        Parent root = loader.load();

        // LẤY CONTROLLER CỦA DASHBOARD VÀ TRUYỀN DỮ LIỆU
        DashboardController dashboardController = loader.getController();
        dashboardController.setupUserContext(username, role); // Hàm này mình đã viết cho bạn ban nãy

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.setTitle("Auction System - Dashboard");
        stage.show();

      } catch (IOException e) {
        messageLabel.setText("Không thể tải màn hình Dashboard!");
        e.printStackTrace();
      }
    } else {
      messageLabel.setText("Sai tài khoản hoặc mật khẩu!");
    }
  }

  @FXML
  private void handleGoToRegister(ActionEvent event) {
    try {
      FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/register-view.fxml"));
      Parent root = loader.load();

      Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
      stage.setScene(new Scene(root));
      stage.setTitle("Auction System - Đăng ký");
      stage.show();
    } catch (IOException e) {
      messageLabel.setText("Không thể tải màn hình đăng ký!");
      e.printStackTrace();
    }
  }
}