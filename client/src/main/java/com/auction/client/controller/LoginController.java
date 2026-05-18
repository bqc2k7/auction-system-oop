package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.User;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.LoginResponse;
import javafx.application.Platform;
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

public class LoginController {

    private static final int TIMEOUT_SECONDS = 10;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Vui lòng nhập đầy đủ tài khoản và mật khẩu!");
            return;
        }

        Client client = MainApp.getGlobalClient();
        if (client == null || !client.isConnected()) {
            messageLabel.setText("Không thể kết nối Server!");
            return;
        }

        messageLabel.setText("Đang đăng nhập...");
        client.sendRequestWithTimeout(new LoginRequest(username, password), response -> {
            Platform.runLater(() -> handleLoginResponse(event, response));
        }, TIMEOUT_SECONDS);
    }

    private void handleLoginResponse(ActionEvent event, Object response) {
        if (response instanceof LoginResponse loginResponse) {
            User user = loginResponse.user();
            MainApp.setCurrentUser(user);
            openDashboard(event, user);
        } else if (response instanceof ErrorResponse error) {
            messageLabel.setText(error.message());
        } else {
            messageLabel.setText("Phản hồi đăng nhập không hợp lệ!");
        }
    }

    private void openDashboard(ActionEvent event, User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/dashboard-view.fxml"));
            Parent root = loader.load();

            DashboardController controller = loader.getController();
            controller.setupUserContext(user.getUsername(), user.getRole());

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Auction System - Dashboard");
            stage.show();
        } catch (IOException e) {
            messageLabel.setText("Lỗi: Không thể tải màn hình hợp lệ!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleGoToRegister(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/register-view.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Auction System - Dang ky");
            stage.show();
        } catch (IOException e) {
            messageLabel.setText("Không thể tải màn hình đăng ký!");
            e.printStackTrace();
        }
    }
}
