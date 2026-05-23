package com.auction.client.controller;

import com.auction.client.AuctionDisplayIds;
import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Item;
import com.auction.client.ui.DialogStyleUtil;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.DeleteAuctionRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.UpdateAuctionRequest;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.Map;
import java.util.Set;

public class SellerAuctionManagementController {
    private static final int TIMEOUT_SECONDS = 10;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private TableView<AuctionRow> auctionTable;
    @FXML private TableColumn<AuctionRow, String> idColumn;
    @FXML private TableColumn<AuctionRow, String> itemColumn;
    @FXML private TableColumn<AuctionRow, String> statusColumn;
    @FXML private TableColumn<AuctionRow, String> startColumn;
    @FXML private TableColumn<AuctionRow, String> endColumn;
    @FXML private TableColumn<AuctionRow, String> minStepColumn;
    @FXML private TextField startField;
    @FXML private TextField endField;
    @FXML private TextField minStepField;
    @FXML private Label messageLabel;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;

    private Client client;
    private Runnable onChangedCallback;
    private Set<Long> sellerItemIds;
    private Map<Long, String> auctionDisplayIds = Map.of();

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();
        idColumn.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        itemColumn.setCellValueFactory(cellData -> cellData.getValue().itemProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        startColumn.setCellValueFactory(cellData -> cellData.getValue().startProperty());
        endColumn.setCellValueFactory(cellData -> cellData.getValue().endProperty());
        minStepColumn.setCellValueFactory(cellData -> cellData.getValue().minStepProperty());
        auctionTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> showAuction(newVal)
        );
    }

    public void setup(Collection<AuctionSummary> summaries,
                      Set<Long> sellerItemIds,
                      Map<Long, String> displayIds,
                      Runnable onChangedCallback) {
        this.onChangedCallback = onChangedCallback;
        this.sellerItemIds = Set.copyOf(sellerItemIds);
        updateDisplayIds(displayIds);
        updateAuctionRows(summaries);
    }

    public void updateDisplayIds(Map<Long, String> displayIds) {
        this.auctionDisplayIds = displayIds == null ? Map.of() : Map.copyOf(displayIds);
    }

    public void updateSummaries(Collection<AuctionSummary> summaries) {
        updateAuctionRows(summaries);
    }

    public Long getSelectedAuctionId() {
        AuctionRow selected = auctionTable.getSelectionModel().getSelectedItem();
        return selected == null ? null : selected.auction().getId();
    }

    public void selectAuction(Long auctionId) {
        if (auctionId == null) {
            return;
        }
        for (AuctionRow row : auctionTable.getItems()) {
            if (auctionId.equals(row.auction().getId())) {
                auctionTable.getSelectionModel().select(row);
                return;
            }
        }
    }

    public void clearSelection() {
        auctionTable.getSelectionModel().clearSelection();
    }

    public boolean isShowingAuction(Long auctionId) {
        return auctionId != null && auctionTable.getItems().stream()
                .anyMatch(row -> auctionId.equals(row.auction().getId()));
    }

    private void updateAuctionRows(Collection<AuctionSummary> summaries) {
        Long selectedId = null;
        AuctionRow selected = auctionTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selectedId = selected.auction().getId();
        }

        auctionTable.setItems(FXCollections.observableArrayList(
                summaries.stream()
                        .map(AuctionSummary::auction)
                        .filter(auction -> sellerItemIds.contains(auction.getItemId()))
                        .peek(Auction::refreshStatus)
                        .map(auction -> new AuctionRow(auction, resolveDisplayId(auction.getId())))
                        .toList()
        ));
        auctionTable.refresh();
        if (selectedId != null) {
            for (AuctionRow row : auctionTable.getItems()) {
                if (selectedId.equals(row.auction().getId())) {
                    auctionTable.getSelectionModel().select(row);
                    return;
                }
            }
        }
        if (!auctionTable.getItems().isEmpty()) {
            auctionTable.getSelectionModel().selectFirst();
        }
    }

    private void showAuction(AuctionRow row) {
        if (row == null) {
            clearForm();
            return;
        }
        Auction auction = row.auction();
        auction.refreshStatus();
        startField.setText(formatTime(auction.getStartTime()));
        endField.setText(formatTime(auction.getEndTime()));
        minStepField.setText(MoneyFormatter.format(auction.getMinStep()));

        setFormDisabled(auction.getStatus() != AuctionStatus.OPEN);
        messageLabel.setText(auction.getStatus() == AuctionStatus.OPEN
                ? ""
                : "Chỉ Auction OPEN mới được sửa/xóa.");
        auctionTable.refresh();
    }

    @FXML
    private void handleSave() {
        AuctionRow row = auctionTable.getSelectionModel().getSelectedItem();
        if (row == null || row.auction().getStatus() != AuctionStatus.OPEN) {
            return;
        }
        LocalDateTime start = parseTime(startField.getText());
        LocalDateTime end = parseTime(endField.getText());
        Double minStep = parseMinStep();
        if (start == null || end == null) {
            messageLabel.setText("Thời gian phải có dạng yyyy-MM-dd HH:mm.");
            return;
        }
        if (!start.isAfter(LocalDateTime.now())) {
            messageLabel.setText("Thời gian bắt đầu phải ở tương lai.");
            return;
        }
        if (!end.isAfter(start)) {
            messageLabel.setText("Thời gian kết thúc phải sau thời gian bắt đầu.");
            return;
        }
        if (minStep == null) {
            messageLabel.setText("Bước nhảy tối thiểu phải là số lớn hơn 0.");
            return;
        }

        sendRequest(
                new UpdateAuctionRequest(row.auction().getId(), start, end, minStep),
                "Cập nhật Auction thành công."
        );
    }

    @FXML
    private void handleDelete() {
        AuctionRow row = auctionTable.getSelectionModel().getSelectedItem();
        if (row == null || row.auction().getStatus() != AuctionStatus.OPEN) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        DialogStyleUtil.styleAlert(confirm);
        confirm.setTitle("Xóa Auction");
        confirm.setHeaderText(null);
        confirm.setContentText("Xóa Auction #" + row.displayId() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        sendRequest(new DeleteAuctionRequest(row.auction().getId()), "Xóa Auction thành công.");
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
        if (request instanceof DeleteAuctionRequest) {
            AuctionRow selected = auctionTable.getSelectionModel().getSelectedItem();
            auctionTable.getItems().remove(selected);
            clearForm();
            return;
        }

        if (request instanceof UpdateAuctionRequest updateRequest) {
            AuctionRow selected = auctionTable.getSelectionModel().getSelectedItem();
            int selectedIndex = auctionTable.getSelectionModel().getSelectedIndex();
            selected.auction().setStartTime(updateRequest.getStartTime());
            selected.auction().setEndTime(updateRequest.getEndTime());
            selected.auction().setMinStep(updateRequest.getMinStep());
            auctionTable.getItems().set(
                    selectedIndex,
                    new AuctionRow(selected.auction(), selected.displayId())
            );
            auctionTable.getSelectionModel().select(selectedIndex);
        }
    }

    private void setBusy(boolean busy) {
        AuctionRow selected = auctionTable.getSelectionModel().getSelectedItem();
        setFormDisabled(busy || selected == null || selected.auction().getStatus() != AuctionStatus.OPEN);
    }

    private void setFormDisabled(boolean disabled) {
        startField.setDisable(disabled);
        endField.setDisable(disabled);
        minStepField.setDisable(disabled);
        saveButton.setDisable(disabled);
        deleteButton.setDisable(disabled);
    }

    private LocalDateTime parseTime(String text) {
        try {
            return LocalDateTime.parse(text.trim(), DATE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private Double parseMinStep() {
        try {
            double minStep = Double.parseDouble(minStepField.getText().trim());
            return minStep > 0 ? minStep : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(DATE_TIME_FORMATTER);
    }

    private void clearForm() {
        startField.clear();
        endField.clear();
        minStepField.clear();
        saveButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private String resolveDisplayId(Long auctionId) {
        return AuctionDisplayIds.resolve(auctionDisplayIds, auctionId);
    }

    public record AuctionRow(Auction auction, String displayId) {
        public SimpleStringProperty idProperty() {
            return new SimpleStringProperty(displayId);
        }

        public SimpleStringProperty itemProperty() {
            Item item = MainApp.getCachedItem(auction.getItemId());
            return new SimpleStringProperty(item == null ? "Item #" + auction.getItemId() : item.getName());
        }

        public SimpleStringProperty statusProperty() {
            return new SimpleStringProperty(auction.getStatus().toString());
        }

        public SimpleStringProperty startProperty() {
            return new SimpleStringProperty(auction.getStartTime().format(DATE_TIME_FORMATTER));
        }

        public SimpleStringProperty endProperty() {
            return new SimpleStringProperty(auction.getEndTime().format(DATE_TIME_FORMATTER));
        }

        public SimpleStringProperty minStepProperty() {
            return new SimpleStringProperty(MoneyFormatter.format(auction.getMinStep()));
        }
    }
}
