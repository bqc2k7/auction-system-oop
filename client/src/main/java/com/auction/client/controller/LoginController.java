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

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Vui lòng nhập đầy đủ tài khoản và mật khẩu!");
        } else {
            // Giả lập logic đăng nhập thành công
            if (username.equals("admin") && password.equals("123")) {
                try {
                    // 1. Nạp file FXML của Dashboard
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/dashboard-view.fxml"));
                    Parent root = loader.load();

                    // 2. Lấy Stage hiện tại từ Event
                    Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();

                    // 3. Đổi Scene sang Dashboard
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
    }
    @FXML
    private void handleGoToRegister(ActionEvent event) {
        try {
            // Chuyển sang màn hình Register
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