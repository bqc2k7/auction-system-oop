package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.Item;
import com.auction.network.dto.CreateAuctionRequest;
import com.auction.network.dto.CreateAuctionResponse;
import com.auction.network.dto.ErrorResponse;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.util.Collection;

public class CreateAuctionDialogController {

    private static final int TIMEOUT_SECONDS = 10;
    private static final int MAX_DURATION_MINUTES = 720;
    private static final int DEFAULT_DURATION_MINUTES = 60;
    private static final int MIN_DURATION_MINUTES = 1;
    private static final int MAX_HOUR_OF_DAY = 23;
    private static final int MIN_HOUR_OF_DAY = 0;
    private static final int MAX_MINUTE_OF_HOUR = 59;
    private static final int MIN_MINUTE_OF_HOUR = 0;

    @FXML private ComboBox<String> itemComboBox;
    @FXML private Label startPriceLabel;
    @FXML private TextField minStepField;
    @FXML private Spinner<Integer> durationSpinner;
    @FXML private Spinner<Integer> startHourSpinner;
    @FXML private Spinner<Integer> startMinuteSpinner;
    @FXML private Label errorLabel;

    private Client client;
    private Runnable onSuccessCallback;

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();

        durationSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                MIN_DURATION_MINUTES,
                MAX_DURATION_MINUTES,
                DEFAULT_DURATION_MINUTES
        ));
        startHourSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                MIN_HOUR_OF_DAY,
                MAX_HOUR_OF_DAY,
                LocalDateTime.now().getHour()
        ));
        startMinuteSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                MIN_MINUTE_OF_HOUR,
                MAX_MINUTE_OF_HOUR,
                LocalDateTime.now().getMinute()
        ));

        itemComboBox.setEditable(true);
        itemComboBox.setPromptText("Nhap itemId hoac chon item vua tao");
        minStepField.setPromptText("Nhap buoc nhay toi thieu");
        enableSpinnerEditing(durationSpinner);
        enableSpinnerEditing(startHourSpinner);
        enableSpinnerEditing(startMinuteSpinner);
        loadCachedItems();
        itemComboBox.setOnAction(event -> updateStartPriceDisplay());
    }

    public void setCurrentUsername(String username) {
        // Server authorizes by login session, so username is not needed in the request.
    }

    public void setOnSuccessCallback(Runnable callback) {
        this.onSuccessCallback = callback;
    }

    private void loadCachedItems() {
        Collection<Item> cachedItems = MainApp.getCachedItems();
        itemComboBox.getItems().clear();
        for (Item item : cachedItems) {
            itemComboBox.getItems().add(item.getId() + " - " + item.getName());
        }

        if (!itemComboBox.getItems().isEmpty()) {
            itemComboBox.setValue(itemComboBox.getItems().get(0));
            updateStartPriceDisplay();
        } else {
            startPriceLabel.setText("Nhap itemId thu cong neu item da co tren Server");
        }
    }

    private void updateStartPriceDisplay() {
        Long itemId = parseSelectedItemId();
        Item item = MainApp.getCachedItem(itemId);
        if (item != null) {
            startPriceLabel.setText(String.format("%.0f VND", item.getStartingPrice()));
        } else if (itemId != null) {
            startPriceLabel.setText("Item #" + itemId + " (chua co chi tiet trong Client)");
        } else {
            startPriceLabel.setText("Nhap itemId hop le");
        }
    }

    @FXML
    private void handleSubmit(ActionEvent event) {
        Long itemId = parseSelectedItemId();
        if (itemId == null) {
            errorLabel.setText("Vui long chon hoac nhap itemId hop le!");
            return;
        }

        if (client == null || !client.isConnected()) {
            errorLabel.setText("Loi ket noi Server!");
            return;
        }

        int duration = durationSpinner.getValue();
        if (duration <= 0) {
            errorLabel.setText("Thoi gian phai lon hon 0!");
            return;
        }

        Double minStep = parseMinStep();
        if (minStep == null) {
            errorLabel.setText("Buoc nhay toi thieu phai la so lon hon 0!");
            return;
        }

        LocalDateTime startTime = buildStartTime();
        LocalDateTime endTime = startTime.plusMinutes(duration);
        CreateAuctionRequest request = new CreateAuctionRequest(itemId, startTime, endTime, minStep);

        client.sendRequestWithTimeout(request, response -> {
            Platform.runLater(() -> handleCreateAuctionResponse(response));
        }, TIMEOUT_SECONDS);
    }

    private LocalDateTime buildStartTime() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime selected = now.withHour(startHourSpinner.getValue())
                .withMinute(startMinuteSpinner.getValue())
                .withSecond(0)
                .withNano(0);
        if (selected.isBefore(now)) {
            return now.minusSeconds(1);
        }
        return selected;
    }

    private void handleCreateAuctionResponse(Object response) {
        if (response instanceof CreateAuctionResponse) {
            if (onSuccessCallback != null) {
                onSuccessCallback.run();
            }
            closeDialog();
        } else if (response instanceof ErrorResponse error) {
            errorLabel.setText("Loi: " + error.message());
        } else {
            errorLabel.setText("Phan hoi tao phien dau gia khong hop le!");
        }
    }

    private Double parseMinStep() {
        String minStepText = minStepField.getText().trim();
        if (minStepText.isEmpty()) {
            return null;
        }
        try {
            double minStep = Double.parseDouble(minStepText);
            return minStep > 0 ? minStep : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long parseSelectedItemId() {
        String selectedItem = itemComboBox.getEditor().getText();
        if (selectedItem == null || selectedItem.trim().isEmpty()) {
            selectedItem = itemComboBox.getValue();
        }
        if (selectedItem == null || selectedItem.trim().isEmpty()) {
            return null;
        }

        String idText = selectedItem.trim().split(" - ")[0].trim();
        try {
            return Long.parseLong(idText);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void enableSpinnerEditing(Spinner<Integer> spinner) {
        spinner.setEditable(true);
        spinner.getEditor().setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d*") ? change : null));
        spinner.getEditor().focusedProperty().addListener((obs, oldValue, newValue) -> {
            if (!newValue) {
                spinner.increment(0);
            }
        });
    }

    @FXML
    private void handleCancel(ActionEvent event) {
        closeDialog();
    }

    private void closeDialog() {
        Stage stage = (Stage) itemComboBox.getScene().getWindow();
        stage.close();
    }
}
