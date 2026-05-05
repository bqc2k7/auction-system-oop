package com.auction.client.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML
    private TextField txtUsername;
    @FXML
    private PasswordField txtPassword;
    @FXML
    private Label lblMessage;
    @FXML
    private Button btnLogin;
    @FXML
    private Button btnRegister;

    @FXML
    protected void onLoginButtonClick() {
        String user = txtUsername.getText();
        String pass = txtPassword.getText();

        if (user.equals("admin") && pass.equals("123")) {
            lblMessage.setText("Đăng nhập thành công!");
            // Sau này sẽ viết code chuyển sang màn hình Dashboard ở đây
        } else {
            lblMessage.setText("Sai tài khoản hoặc mật khẩu!");
        }
    }
}