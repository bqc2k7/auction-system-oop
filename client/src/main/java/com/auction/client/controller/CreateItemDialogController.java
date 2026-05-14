package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.Item;
import com.auction.network.dto.CreateItemRequest;
import com.auction.network.dto.CreateItemResponse;
import com.auction.network.dto.ErrorResponse;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class CreateItemDialogController {

    private static final int TIMEOUT_SECONDS = 10;

    @FXML private TextField itemNameField;
    @FXML private ComboBox<String> categoryComboBox;
    @FXML private TextField priceField;
    @FXML private TextArea descriptionArea;
    @FXML private Label errorLabel;

    private Client client;
    private Runnable onSuccessCallback;

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();

        if (categoryComboBox != null) {
            categoryComboBox.getItems().addAll("ELECTRONICS", "VEHICLE", "ART");
            categoryComboBox.setValue("ELECTRONICS");
        }
    }

    public void setOnSuccessCallback(Runnable callback) {
        this.onSuccessCallback = callback;
    }

    @FXML
    private void handleSubmit(ActionEvent event) {
        String name = itemNameField.getText().trim();
        String category = categoryComboBox.getValue();
        String description = descriptionArea.getText().trim();
        String priceText = priceField.getText().trim();

        if (name.isEmpty()) {
            errorLabel.setText("Vui long nhap ten san pham!");
            return;
        }
        if (category == null || category.isEmpty()) {
            errorLabel.setText("Vui long chon loai san pham!");
            return;
        }
        if (priceText.isEmpty()) {
            errorLabel.setText("Vui long nhap gia khoi diem!");
            return;
        }

        try {
            double price = Double.parseDouble(priceText);
            if (price <= 0) {
                errorLabel.setText("Gia khoi diem phai lon hon 0!");
                return;
            }

            if (client == null || !client.isConnected()) {
                errorLabel.setText("Loi ket noi Server!");
                return;
            }

            CreateItemRequest request = new CreateItemRequest(category, name, description, price);
            client.sendRequestWithTimeout(request, response -> {
                Platform.runLater(() -> handleCreateItemResponse(response));
            }, TIMEOUT_SECONDS);
        } catch (NumberFormatException e) {
            errorLabel.setText("Gia phai la mot so!");
        }
    }

    private void handleCreateItemResponse(Object response) {
        if (response instanceof CreateItemResponse createItemResponse) {
            Item item = createItemResponse.item();
            MainApp.cacheItem(item);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Thanh cong");
            alert.setHeaderText(null);
            alert.setContentText("San pham da duoc tao thanh cong! ID: " + item.getId());
            alert.showAndWait();

            if (onSuccessCallback != null) {
                onSuccessCallback.run();
            }
            closeDialog();
        } else if (response instanceof ErrorResponse error) {
            errorLabel.setText("Loi: " + error.message());
        } else {
            errorLabel.setText("Phan hoi tao san pham khong hop le!");
        }
    }

    @FXML
    private void handleCancel(ActionEvent event) {
        closeDialog();
    }

    private void closeDialog() {
        Stage stage = (Stage) itemNameField.getScene().getWindow();
        stage.close();
    }
}
