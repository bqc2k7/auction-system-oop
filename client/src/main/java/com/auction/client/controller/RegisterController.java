package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.RegisterRequest;
import com.auction.network.dto.SuccessResponse;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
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
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class RegisterController {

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
    @FXML private PasswordField confirmPasswordField;
    @FXML private ToggleButton bidderToggle;
    @FXML private ToggleButton sellerToggle;
    @FXML private Label messageLabel;
    @FXML private Button registerButton;
    @FXML private Button backButton;
    @FXML private VBox authCard;

    private final ToggleGroup roleToggleGroup = new ToggleGroup();

    @FXML
    public void initialize() {
        if (bidderToggle != null && sellerToggle != null) {
            bidderToggle.setToggleGroup(roleToggleGroup);
            sellerToggle.setToggleGroup(roleToggleGroup);
            roleToggleGroup.selectToggle(bidderToggle);
        }
        playEntranceAnimation();
    }

    @FXML
    private void handleRegister(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String role = resolveSelectedRole();

        if (username.isEmpty() || password.isEmpty() || role == null) {
            showMessage("Vui lòng nhập đầy đủ thông tin!", MESSAGE_ERROR_CLASS);
            return;
        }
        if (!password.equals(confirmPassword)) {
            showMessage("Mật khẩu xác nhận không khớp!", MESSAGE_ERROR_CLASS);
            return;
        }

        Client client = MainApp.getGlobalClient();
        if (client == null || !client.isConnected()) {
            showMessage("Lỗi kết nối: Server không khả dụng.", MESSAGE_ERROR_CLASS);
            return;
        }

        setButtonsDisabled(true);
        showMessage("Đang đăng ký...", MESSAGE_INFO_CLASS);

        RegisterRequest request = new RegisterRequest(
                username,
                password,
                username + "@auction.com",
                "Default Address",
                role
        );

        client.sendRequestWithTimeout(request, response -> {
            Platform.runLater(() -> handleRegisterResponse(username, role, response));
        }, TIMEOUT_SECONDS);
    }

    private void handleRegisterResponse(String username, String role, Object response) {
        setButtonsDisabled(false);
        if (response instanceof SuccessResponse success) {
            showMessage(success.message() + ". Hãy quay lại để đăng nhập.", MESSAGE_SUCCESS_CLASS);
            System.out.println("Registered user: " + username + " | Role: " + role);
        } else if (response instanceof ErrorResponse error) {
            showMessage(error.message(), MESSAGE_ERROR_CLASS);
        } else {
            showMessage("Phản hồi đăng ký không hợp lệ!", MESSAGE_ERROR_CLASS);
        }
    }

    private String resolveSelectedRole() {
        if (roleToggleGroup.getSelectedToggle() == bidderToggle) {
            return "BIDDER";
        }
        if (roleToggleGroup.getSelectedToggle() == sellerToggle) {
            return "SELLER";
        }
        return null;
    }

    private void setButtonsDisabled(boolean disabled) {
        registerButton.setDisable(disabled);
        backButton.setDisable(disabled);
    }

    private void showMessage(String message, String messageClass) {
        messageLabel.getStyleClass().removeAll(MESSAGE_STATE_CLASSES);
        messageLabel.getStyleClass().add(messageClass);
        if (MESSAGE_ERROR_CLASS.equals(messageClass)) {
            messageLabel.setTextFill(Color.RED);
        } else if (MESSAGE_SUCCESS_CLASS.equals(messageClass)) {
            messageLabel.setTextFill(Color.GREEN);
        } else {
            messageLabel.setTextFill(Color.BLACK);
        }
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
            stage.setMaximized(true);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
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
