package com.auction.client.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.io.IOException;

public class RegisterController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private PasswordField confirmPasswordField;
  @FXML private ComboBox<String> roleComboBox;
  @FXML private Label messageLabel;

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
    } else if (LoginController.userPasswords.containsKey(username)) {
      messageLabel.setTextFill(Color.RED);
      messageLabel.setText("Tên đăng nhập đã tồn tại!");
    } else {
      // LƯU TẠM VÀO BỘ NHỚ (Fake Database để test)
      // Sau này bạn thay đoạn này bằng: client.send(new Request(RequestType.REGISTER, ...))
      LoginController.userPasswords.put(username, password);
      LoginController.userRoles.put(username, role.toUpperCase());

      messageLabel.setTextFill(Color.GREEN);
      messageLabel.setText("Đăng ký thành công! Hãy ấn Quay lại để đăng nhập.");
      System.out.println("Đã lưu tạm User: " + username + " | Role: " + role.toUpperCase());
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