package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.RegisterRequest;
import com.auction.network.dto.SuccessResponse;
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

    private static final int TIMEOUT_SECONDS = 10;

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label messageLabel;
    @FXML private Button registerButton;
    @FXML private Button backButton;

    @FXML
    public void initialize() {
        if (roleComboBox != null) {
            roleComboBox.getItems().addAll("Seller", "Bidder");
            roleComboBox.setValue("Bidder");
        }
    }

    @FXML
    private void handleRegister(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String role = roleComboBox.getValue();

        if (username.isEmpty() || password.isEmpty() || role == null) {
            showMessage("Vui lòng nhập đầy đủ thông tin!", Color.RED);
            return;
        }
        if (!password.equals(confirmPassword)) {
            showMessage("Mật khẩu xác nhận không khớp!", Color.RED);
            return;
        }

        Client client = MainApp.getGlobalClient();
        if (client == null || !client.isConnected()) {
            showMessage("Lỗi kết nối: Server không khả dụng.", Color.RED);
            return;
        }

        setButtonsDisabled(true);
        showMessage("Đang đăng ký...", Color.BLACK);

        RegisterRequest request = new RegisterRequest(
                username,
                password,
                username + "@auction.com",
                "Default Address",
                role.toUpperCase()
        );

        client.sendRequestWithTimeout(request, response -> {
            Platform.runLater(() -> handleRegisterResponse(username, role, response));
        }, TIMEOUT_SECONDS);
    }

    private void handleRegisterResponse(String username, String role, Object response) {
        setButtonsDisabled(false);
        if (response instanceof SuccessResponse success) {
            showMessage(success.message() + ". Hãy quay lại để đăng nhập.", Color.GREEN);
            System.out.println("Registered user: " + username + " | Role: " + role.toUpperCase());
        } else if (response instanceof ErrorResponse error) {
            showMessage(error.message(), Color.RED);
        } else {
            showMessage("Phản hồi đăng ký không hợp lệ!", Color.RED);
        }
    }

    private void setButtonsDisabled(boolean disabled) {
        registerButton.setDisable(disabled);
        backButton.setDisable(disabled);
    }

    private void showMessage(String message, Color color) {
        messageLabel.setTextFill(color);
        messageLabel.setText(message);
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
