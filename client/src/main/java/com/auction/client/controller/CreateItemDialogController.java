package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.dto.CreateItemRequest;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class CreateItemDialogController {

  public static final int TIMEOUT_SECONDS = 10;
  @FXML private TextField itemNameField;
  @FXML private ComboBox<String> categoryComboBox;
  @FXML private TextField priceField;
  @FXML private TextArea descriptionArea;
  @FXML private Label errorLabel;

  private Client client;
  private Runnable onSuccessCallback; // Callback khi tạo thành công

  @FXML
  public void initialize() {
    client = MainApp.getGlobalClient();

    // Thêm các danh mục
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
    String priceStr = priceField.getText().trim();

    // Validate
    if (name.isEmpty()) {
      errorLabel.setText("Vui lòng nhập tên sản phẩm!");
      return;
    }
    if (priceStr.isEmpty()) {
      errorLabel.setText("Vui lòng nhập giá khởi điểm!");
      return;
    }

    try {
      double price = Double.parseDouble(priceStr);
      if (price <= 0) {
        errorLabel.setText("Giá khởi điểm phải lớn hơn 0!");
        return;
      }

      if (client == null || !client.isConnected()) {
        errorLabel.setText("Lỗi kết nối Server!");
        return;
      }

      // Tạo CreateItemRequest DTO
      CreateItemRequest createItemRequest = new CreateItemRequest(category, name, description, price);

      // Gửi request CREATE_ITEM
      client.sendRequestWithTimeout(
        new Request(RequestType.CREATE_ITEM, createItemRequest),
        response -> {
          Platform.runLater(() -> {
            if (response.isSuccess()) {
              System.out.println("✓ Tạo sản phẩm thành công!");
              // Hiển thị thông báo thành công
              Alert alert = new Alert(AlertType.INFORMATION);
              alert.setTitle("Thành công");
              alert.setHeaderText(null);
              alert.setContentText("Sản phẩm đã được tạo thành công!");
              alert.showAndWait();

              // Gọi callback nếu có
              if (onSuccessCallback != null) {
                onSuccessCallback.run();
              }
              // Đóng dialog
              Stage stage = (Stage) itemNameField.getScene().getWindow();
              stage.close();
            } else {
              errorLabel.setText("Lỗi: " + response.getMessage());
            }
          });
        },
              TIMEOUT_SECONDS // Timeout 10 giây
      );

    } catch (NumberFormatException e) {
      errorLabel.setText("Giá phải là một số!");
    }
  }

  @FXML
  private void handleCancel(ActionEvent event) {
    Stage stage = (Stage) itemNameField.getScene().getWindow();
    stage.close();
  }
}
