package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.MoneyFormatter;
import com.auction.model.Art;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.Vehicle;
import com.auction.client.ui.DialogStyleUtil;
import com.auction.network.dto.DeleteItemRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.UpdateItemRequest;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SellerItemManagementController {
    private static final int TIMEOUT_SECONDS = 10;

    @FXML private TableView<ItemRow> itemTable;
    @FXML private TableColumn<ItemRow, String> idColumn;
    @FXML private TableColumn<ItemRow, String> nameColumn;
    @FXML private TableColumn<ItemRow, String> typeColumn;
    @FXML private TableColumn<ItemRow, String> priceColumn;
    @FXML private TableColumn<ItemRow, String> lockColumn;
    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField nameField;
    @FXML private TextField priceField;
    @FXML private TextArea descriptionArea;
    @FXML private Label messageLabel;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;

    private final Set<Long> assignedItemIds = new HashSet<>();
    private List<ItemRow> itemRows = List.of();
    private ItemRow selectedRow;
    private Client client;
    private Runnable onChangedCallback;

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();
        typeComboBox.getItems().setAll("ELECTRONICS", "VEHICLE", "ART");
        if (itemTable == null) {
            return;
        }
        idColumn.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        typeColumn.setCellValueFactory(cellData -> cellData.getValue().typeProperty());
        priceColumn.setCellValueFactory(cellData -> cellData.getValue().priceProperty());
        lockColumn.setCellValueFactory(cellData -> cellData.getValue().lockProperty());
        itemTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> showItem(newVal)
        );
    }

    public void setup(Collection<Item> items, Set<Long> assignedIds, Runnable onChangedCallback) {
        this.onChangedCallback = onChangedCallback;
        assignedItemIds.clear();
        if (assignedIds != null) {
            assignedItemIds.addAll(assignedIds);
        }
        itemRows = items.stream()
                .map(item -> new ItemRow(item, assignedItemIds.contains(item.getId())))
                .toList();
        if (itemTable == null) {
            if (!itemRows.isEmpty()) {
                showItem(itemRows.get(0));
            } else {
                clearForm();
            }
            return;
        }
        itemTable.setItems(FXCollections.observableArrayList(itemRows));
        if (!itemTable.getItems().isEmpty()) {
            itemTable.getSelectionModel().selectFirst();
        }
    }

    public void selectItem(Long itemId) {
        if (itemId == null) {
            return;
        }
        Collection<ItemRow> rows = itemTable == null ? itemRows : itemTable.getItems();
        for (ItemRow row : rows) {
            if (itemId.equals(row.item().getId())) {
                if (itemTable == null) {
                    showItem(row);
                } else {
                    itemTable.getSelectionModel().select(row);
                }
                return;
            }
        }
    }

    private void showItem(ItemRow row) {
        selectedRow = row;
        if (row == null) {
            clearForm();
            return;
        }
        Item item = row.item();
        typeComboBox.setValue(item.getItemType());
        nameField.setText(item.getName());
        priceField.setText(MoneyFormatter.format(item.getStartingPrice()));
        descriptionArea.setText(item.getDescription());

        setFormDisabled(row.locked());
        messageLabel.setText(row.locked() ? "Item đã gán vào Auction nên không thể sửa/xóa." : "");
    }

    @FXML
    private void handleSave() {
        ItemRow row = getSelectedRow();
        if (row == null || row.locked()) {
            return;
        }
        Double price = parsePrice();
        if (price == null) {
            messageLabel.setText("Giá khởi điểm phải là số lớn hơn 0.");
            return;
        }
        String type = typeComboBox.getValue();
        String name = nameField.getText().trim();
        String description = descriptionArea.getText().trim();
        if (type == null || name.isBlank()) {
            messageLabel.setText("Vui lòng nhập đủ loại và tên sản phẩm.");
            return;
        }

        UpdateItemRequest request = new UpdateItemRequest(row.item().getId(), type, name, description, price);
        sendRequest(request, "Cập nhật Item thành công.");
    }

    @FXML
    private void handleDelete() {
        ItemRow row = getSelectedRow();
        if (row == null || row.locked()) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        DialogStyleUtil.styleAlert(confirm);
        confirm.setTitle("Xóa Item");
        confirm.setHeaderText(null);
        confirm.setContentText("Xóa Item #" + row.item().getId() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        sendRequest(new DeleteItemRequest(row.item().getId()), "Xóa Item thành công.");
    }

    @FXML
    private void handleClose(ActionEvent event) {
        closeDialog();
    }

    private void sendRequest(Object request, String successMessage) {
        if (client == null || !client.isConnected()) {
            messageLabel.setText("Không kết nối được Server.");
            return;
        }
        setBusy(true);
        client.sendRequestWithTimeout(request, response -> Platform.runLater(() -> {
            setBusy(false);
            if (response instanceof SuccessResponse) {
                applySuccessfulChange(request);
                messageLabel.setText(successMessage);
                if (onChangedCallback != null) {
                    onChangedCallback.run();
                }
            } else if (response instanceof ErrorResponse error) {
                messageLabel.setText("Lỗi: " + error.message());
            } else {
                messageLabel.setText("Phản hồi Server không hợp lệ.");
            }
        }), TIMEOUT_SECONDS);
    }

    private void applySuccessfulChange(Object request) {
        if (request instanceof DeleteItemRequest) {
            ItemRow selected = getSelectedRow();
            if (itemTable != null) {
                itemTable.getItems().remove(selected);
            }
            itemRows = itemRows.stream()
                    .filter(row -> selected == null || !selected.item().getId().equals(row.item().getId()))
                    .toList();
            clearForm();
            return;
        }

        if (request instanceof UpdateItemRequest updateRequest) {
            Item updatedItem = buildItem(updateRequest);
            ItemRow updatedRow = new ItemRow(updatedItem, false);
            if (itemTable != null) {
                int selectedIndex = itemTable.getSelectionModel().getSelectedIndex();
                itemTable.getItems().set(selectedIndex, updatedRow);
                itemTable.getSelectionModel().select(selectedIndex);
            } else {
                showItem(updatedRow);
            }
            itemRows = itemRows.stream()
                    .map(row -> updatedItem.getId().equals(row.item().getId()) ? updatedRow : row)
                    .toList();
            MainApp.cacheItem(updatedItem);
        }
    }

    private Item buildItem(UpdateItemRequest request) {
        Long ownerId = MainApp.getCurrentUser() == null ? null : MainApp.getCurrentUser().getId();
        return switch (request.getType().toUpperCase()) {
            case "ART" -> new Art(
                    request.getItemId(), request.getName(), request.getDescription(),
                    request.getStartingPrice(), ownerId
            );
            case "VEHICLE" -> new Vehicle(
                    request.getItemId(), request.getName(), request.getDescription(),
                    request.getStartingPrice(), ownerId
            );
            default -> new Electronics(
                    request.getItemId(), request.getName(), request.getDescription(),
                    request.getStartingPrice(), ownerId
            );
        };
    }

    private void setBusy(boolean busy) {
        ItemRow selected = getSelectedRow();
        setFormDisabled(busy || (selected != null && selected.locked()));
    }

    private ItemRow getSelectedRow() {
        return itemTable == null ? selectedRow : itemTable.getSelectionModel().getSelectedItem();
    }

    private void closeDialog() {
        if (saveButton != null && saveButton.getScene() != null) {
            javafx.stage.Stage stage = (javafx.stage.Stage) saveButton.getScene().getWindow();
            stage.close();
        }
    }

    private void setFormDisabled(boolean disabled) {
        typeComboBox.setDisable(disabled);
        nameField.setDisable(disabled);
        priceField.setDisable(disabled);
        descriptionArea.setDisable(disabled);
        saveButton.setDisable(disabled);
        deleteButton.setDisable(disabled);
    }

    private Double parsePrice() {
        try {
            double price = parseMoney(priceField.getText());
            return price > 0 ? price : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double parseMoney(String text) {
        String normalized = text == null ? "" : text.trim().replace("VND", "").trim();
        if (normalized.indexOf('.') != normalized.lastIndexOf('.')) {
            normalized = normalized.replace(".", "");
        } else if (normalized.matches("\\d{1,3}\\.\\d{3}")) {
            normalized = normalized.replace(".", "");
        }
        return Double.parseDouble(normalized);
    }

    private void clearForm() {
        typeComboBox.setValue(null);
        nameField.clear();
        priceField.clear();
        descriptionArea.clear();
        saveButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    public record ItemRow(Item item, boolean locked) {
        public SimpleStringProperty idProperty() {
            return new SimpleStringProperty(String.valueOf(item.getId()));
        }

        public SimpleStringProperty nameProperty() {
            return new SimpleStringProperty(item.getName());
        }

        public SimpleStringProperty typeProperty() {
            return new SimpleStringProperty(item.getItemType());
        }

        public SimpleStringProperty priceProperty() {
            return new SimpleStringProperty(MoneyFormatter.format(item.getStartingPrice()));
        }

        public SimpleStringProperty lockProperty() {
            return new SimpleStringProperty(locked ? "Đã gán Auction" : "Có thể sửa/xóa");
        }
    }
}
