package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.Response;
import com.auction.model.User;
import com.auction.network.dto.LoginRequest;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController {

    public static final int TIMEOUT_SECONDS = 10;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label messageLabel;
    @FXML
    private Button loginButton;
    @FXML
    private Button registerButton;

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Vui lòng nhập đầy đủ tài khoản và mật khẩu!");
            return;
        }

        Client client = MainApp.getGlobalClient();
        if (client == null || !client.isConnected()) {
            messageLabel.setText("Lỗi kết nối! Server không khả dụng. Vui lòng khởi động Server trước.");
            return;
        }

        // Disable button khi đang chờ response
        loginButton.setDisable(true);
        registerButton.setDisable(true);
        messageLabel.setText("Đang kết nối...");

        // Gửi Request LOGIN đến Server với callback riêng
        LoginRequest loginRequest = new LoginRequest(username, password);

        client.sendRequestWithTimeout(
                new Request(RequestType.LOGIN, loginRequest),
                response -> {
                    Platform.runLater(() -> {
                        loginButton.setDisable(false);
                        registerButton.setDisable(false);
                        handleLoginResponse(response, username, event);
                    });
                },
                TIMEOUT_SECONDS // Timeout 10 giây
        );
    }

    private void handleLoginResponse(Response response, String username, ActionEvent event) {
        if (response.isSuccess()) {
            // Đăng nhập thành công - lấy role từ User object
            User loggedInUser = (User) response.getData();
            String role = loggedInUser.getRole();

            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/com/auction/client/view/dashboard-view.fxml"));
                Parent root = loader.load();

                DashboardController dashboardController = loader.getController();
                dashboardController.setupUserContext(username, role);

                Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                stage.setScene(new Scene(root));
                stage.setTitle("Auction System - Dashboard");
                stage.show();

            } catch (IOException e) {
                messageLabel.setText("Không thể tải màn hình Dashboard!");
                e.printStackTrace();
            }
        } else {
            messageLabel.setText(response.getMessage());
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