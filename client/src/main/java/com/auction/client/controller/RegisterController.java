package com.auction.client.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;

public class RegisterController {

    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label messageLabel;

    @FXML
    private void handleRegister(ActionEvent event) {
        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Logic kiểm tra cơ bản
        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Vui lòng nhập đầy đủ thông tin!");
        } else if (!password.equals(confirmPassword)) {
            messageLabel.setText("Mật khẩu xác nhận không khớp!");
        } else {
            // Sau này bạn sẽ gọi API hoặc lưu vào Database ở đây
            messageLabel.setTextFill(javafx.scene.paint.Color.GREEN);
            messageLabel.setText("Đăng ký thành công!");
            System.out.println("User đăng ký: " + username);
        }
    }

    @FXML
    private void handleBackToLogin(ActionEvent event) {
        try {
            // Tải lại màn hình Login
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