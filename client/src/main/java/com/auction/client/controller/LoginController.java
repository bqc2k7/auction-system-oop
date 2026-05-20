package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.flow.login.LoginFlow;
import com.auction.client.flow.login.LoginResponseAction;
import com.auction.client.flow.login.LoginValidationResult;
import com.auction.network.dto.LoginRequest;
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

    private final LoginFlow loginFlow = new LoginFlow();

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        LoginValidationResult validation = loginFlow.validateInput(username, password);
        if (!validation.ok()) {
            messageLabel.setText(validation.errorMessage());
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
        LoginResponseAction action = loginFlow.mapResponse(response);
        switch (action.kind()) {
            case SUCCESS -> {
                MainApp.setCurrentUser(action.user());
                openDashboard(event, action.user());
            }
            case ERROR -> messageLabel.setText(action.errorMessage());
            default -> messageLabel.setText(action.errorMessage());
        }
    }

    private void openDashboard(ActionEvent event, com.auction.model.User user) {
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
