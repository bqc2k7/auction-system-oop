package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.Item;
import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.dto.CreateAuctionRequest;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.util.List;

public class CreateAuctionDialogController {

  public static final int TIMEOUT_SECONDS = 10;
  private static final int MAX_DURATION_MINUTES = 720;
  private static final int DEFAULT_DURATION_MINUTES = 60;
  private static final int MIN_DURATION_MINUTES = 1;

  private static final int MAX_HOUR_OF_DAY = 23;
  private static final int MIN_HOUR_OF_DAY = 0;

  @FXML private ComboBox<String> itemComboBox;
  @FXML private Label startPriceLabel;
  @FXML private TextField minStepField;
  @FXML private Spinner<Integer> durationSpinner;
  @FXML private Spinner<Integer> startHourSpinner;
  @FXML private Label errorLabel;

  private Client client;
  private String currentUsername;
  private List<Item> availableItems;
  private Runnable onSuccessCallback;

  @FXML
  public void initialize() {
    client = MainApp.getGlobalClient();

    // Setup Spinner cho duration (phút)
    SpinnerValueFactory<Integer> durationFactory =
            new SpinnerValueFactory.IntegerSpinnerValueFactory(
                    MIN_DURATION_MINUTES,
                    MAX_DURATION_MINUTES,
                    DEFAULT_DURATION_MINUTES
            );
    durationSpinner.setValueFactory(durationFactory);

    // Setup Spinner cho start hour
    SpinnerValueFactory<Integer> hourFactory =
            new SpinnerValueFactory.IntegerSpinnerValueFactory(
                    MIN_HOUR_OF_DAY,
                    MAX_HOUR_OF_DAY,
                    LocalDateTime.now().getHour()
            );
    startHourSpinner.setValueFactory(hourFactory);

    // Load danh sách item từ Server
    loadAvailableItems();
  }

  public void setCurrentUsername(String username) {
    this.currentUsername = username;
  }

  public void setOnSuccessCallback(Runnable callback) {
    this.onSuccessCallback = callback;
  }

  private void loadAvailableItems() {
    if (client == null || !client.isConnected()) {
      errorLabel.setText("Lỗi kết nối Server!");
      return;
    }

    // Gửi request GET_ITEMS để lấy danh sách item có sẵn cho seller
    client.sendRequestWithTimeout(
      new Request(RequestType.GET_ITEMS, null),
      response -> {
        Platform.runLater(() -> {
          if (response.isSuccess()) {
            // Get list of items
            List<Item> items = (List<Item>) response.getData();
            if (items != null && !items.isEmpty()) {
              // Populate combo box with items
              itemComboBox.getItems().clear();
              for (Item item : items) {
                itemComboBox.getItems().add(item.getId() + " - " + item.getName());
              }
              itemComboBox.setValue(itemComboBox.getItems().get(0));
              availableItems = items;

              // Thêm listener để khi chọn item, hiển thị giá khởi điểm
              itemComboBox.setOnAction(e -> updateStartPriceDisplay());

              // Hiển thị giá cho item đầu tiên
              updateStartPriceDisplay();
            } else {
              errorLabel.setText("Không có sản phẩm nào có sẵn!");
            }
          } else {
            errorLabel.setText("Lỗi tải danh sách sản phẩm: " + response.getMessage());
          }
        });
      },
            TIMEOUT_SECONDS
    );
  }

  private void updateStartPriceDisplay() {
    String selectedItem = itemComboBox.getValue();
    if (selectedItem == null || availableItems == null) {
      startPriceLabel.setText("Chọn sản phẩm để xem giá");
      return;
    }

    String itemIdStr = selectedItem.split(" - ")[0];
    try {
      Long itemId = Long.parseLong(itemIdStr);
      for (Item item : availableItems) {
        if (item.getId().equals(itemId)) {
          startPriceLabel.setText(String.format("%.0f VNĐ", item.getStartingPrice()));
          return;
        }
      }
    } catch (NumberFormatException e) {
      startPriceLabel.setText("Lỗi tải giá");
    }
  }

  @FXML
  private void handleSubmit(ActionEvent event) {
    String selectedItem = itemComboBox.getValue();
    String startPriceStr = startPriceLabel.getText().trim();
    String minStepStr = minStepField.getText().trim();

    if (selectedItem == null || selectedItem.isEmpty()) {
      errorLabel.setText("Vui lòng chọn sản phẩm!");
      return;
    }
    if (startPriceStr.isEmpty()) {
      errorLabel.setText("Vui lòng nhập giá khởi điểm!");
      return;
    }
    if (minStepStr.isEmpty()) {
      errorLabel.setText("Vui lòng nhập bước nhảy tối thiểu!");
      return;
    }

      try {
      double startPrice = Double.parseDouble(startPriceStr);
      double minStep = Double.parseDouble(minStepStr);
      int duration = durationSpinner.getValue();

      if (startPrice <= 0 || minStep <= 0 || duration <= 0) {
        errorLabel.setText("Giá và bước nhảy phải lớn hơn 0!");
        return;
      }

      if (client == null || !client.isConnected()) {
        errorLabel.setText("Lỗi kết nối Server!");
        return;
      }

      // Lấy itemId từ combobox
      String itemIdStr = selectedItem.split(" - ")[0];
      Long itemId = Long.parseLong(itemIdStr);

      // Calculate times
      java.time.LocalDateTime startTime = java.time.LocalDateTime.now().minusSeconds(1);
      java.time.LocalDateTime endTime = startTime.plusMinutes(duration);

      // Tạo CreateAuctionRequest DTO
      CreateAuctionRequest createAuctionRequest = new CreateAuctionRequest(itemId, startTime, endTime);

      // Gửi request CREATE_AUCTION
      client.sendRequestWithTimeout(
        new Request(RequestType.CREATE_AUCTION, createAuctionRequest),
        response -> {
          Platform.runLater(() -> {
            if (response.isSuccess()) {
              System.out.println("✓ Tạo phiên đấu giá thành công!");
              if (onSuccessCallback != null) {
                onSuccessCallback.run();
              }
              Stage stage = (Stage) itemComboBox.getScene().getWindow();
              stage.close();
            } else {
              errorLabel.setText("Lỗi: " + response.getMessage());
            }
          });
        },
              TIMEOUT_SECONDS
      );

    } catch (NumberFormatException e) {
      errorLabel.setText("Giá/bước nhảy phải là số!");
    } catch (Exception e) {
      errorLabel.setText("Lỗi: " + e.getMessage());
    }
  }

  @FXML
  private void handleCancel(ActionEvent event) {
    Stage stage = (Stage) itemComboBox.getScene().getWindow();
    stage.close();
  }
}

































