package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.User;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.LoginRequest;
import com.auction.network.dto.LoginResponse;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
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
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class LoginController {

    private static final int TIMEOUT_SECONDS = 10;
    private static final int ENTRANCE_OFFSET_Y = 18;
    private static final int ENTRANCE_DURATION_MS = 260;
    private static final String MESSAGE_INFO_CLASS = "auth-message-info";
    private static final String MESSAGE_ERROR_CLASS = "auth-message-error";
    private static final String MESSAGE_SUCCESS_CLASS = "auth-message-success";
    private static final String[] MESSAGE_STATE_CLASSES = {
            MESSAGE_INFO_CLASS,
            MESSAGE_ERROR_CLASS,
            MESSAGE_SUCCESS_CLASS
    };

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label messageLabel;
    @FXML private VBox authCard;

    @FXML
    public void initialize() {
        playEntranceAnimation();
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showMessage("Vui lòng nhập đầy đủ tài khoản và mật khẩu!", MESSAGE_ERROR_CLASS);
            return;
        }

        Client client = MainApp.getGlobalClient();
        if (client == null || !client.isConnected()) {
            showMessage("Không thể kết nối Server!", MESSAGE_ERROR_CLASS);
            return;
        }

        showMessage("Đang đăng nhập...", MESSAGE_INFO_CLASS);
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
            showMessage(error.message(), MESSAGE_ERROR_CLASS);
        } else {
            showMessage("Phản hồi đăng nhập không hợp lệ!", MESSAGE_ERROR_CLASS);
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
            stage.setMaximized(true);
            stage.show();
        } catch (IOException e) {
            showMessage("Lỗi: Không thể tải màn hình hợp lệ!", MESSAGE_ERROR_CLASS);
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
            showMessage("Không thể tải màn hình đăng ký!", MESSAGE_ERROR_CLASS);
            e.printStackTrace();
        }
    }

    private void showMessage(String message, String messageClass) {
        messageLabel.getStyleClass().removeAll(MESSAGE_STATE_CLASSES);
        messageLabel.getStyleClass().add(messageClass);
        messageLabel.setText(message);
    }

    private void playEntranceAnimation() {
        if (authCard == null) {
            return;
        }
        authCard.setOpacity(0);
        authCard.setTranslateY(ENTRANCE_OFFSET_Y);

        FadeTransition fade = new FadeTransition(Duration.millis(ENTRANCE_DURATION_MS), authCard);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(ENTRANCE_DURATION_MS), authCard);
        slide.setFromY(ENTRANCE_OFFSET_Y);
        slide.setToY(0);

        fade.play();
        slide.play();
    }
}
