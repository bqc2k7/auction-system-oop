package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetAuctionsRequest;
import com.auction.network.dto.GetAuctionsResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.PlaceBidRequest;
import com.auction.network.dto.SetAutoBidRequest;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.WatchAuctionRequest;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class DashboardController {

    private static final int TIMEOUT_SECONDS = 10;

    @FXML private Label userInfoLabel;
    @FXML private Label userRoleLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterComboBox;

    @FXML private TableView<AuctionRow> auctionTable;
    @FXML private TableColumn<AuctionRow, String> idColumn;
    @FXML private TableColumn<AuctionRow, String> nameColumn;
    @FXML private TableColumn<AuctionRow, String> currentPriceColumn;
    @FXML private TableColumn<AuctionRow, String> minStepColumn;
    @FXML private TableColumn<AuctionRow, String> timeColumn;
    @FXML private TableColumn<AuctionRow, String> statusColumn;
    @FXML private TableColumn<AuctionRow, String> actionColumn;

    @FXML private Label detailProductName;
    @FXML private Label detailDescription;
    @FXML private Label startPriceLabel;
    @FXML private Label totalBidsLabel;
    @FXML private Label minStepDetailLabel;

    @FXML private VBox bidderPanel;
    @FXML private VBox sellerPanel;
    @FXML private VBox adminPanel;

    @FXML private ListView<String> bidHistoryListView;
    @FXML private TextField bidAmountField;
    @FXML private TextField maxPriceField;
    @FXML private Button autoBidToggleButton;

    private String currentUsername;
    private String currentRole;
    private Client client;
    private List<Auction> allAuctions = new ArrayList<>();
    private Auction selectedAuction;
    private final Map<Long, Double> localAutoBids = new HashMap<>();

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();

        if (statusFilterComboBox != null) {
            statusFilterComboBox.getItems().setAll("ALL", "OPEN", "RUNNING", "FINISHED", "CANCELED", "PAID");
            statusFilterComboBox.setValue("ALL");
            statusFilterComboBox.setOnAction(event -> applyLocalFilters());
        }

        idColumn.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        currentPriceColumn.setCellValueFactory(cellData -> cellData.getValue().currentPriceProperty());
        minStepColumn.setCellValueFactory(cellData -> cellData.getValue().minStepProperty());
        timeColumn.setCellValueFactory(cellData -> cellData.getValue().timeProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

        if (auctionTable != null) {
            auctionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) {
                    updateDetailPanel(newVal);
                    watchAuction(newVal.getAuction());
                }
            });
        }

        hideAllPanels();
        if (client != null) {
            client.setResponseListener(this::handleServerPush);
        }
    }

    public void setupUserContext(String username, String role) {
        currentUsername = username;
        currentRole = role;

        userInfoLabel.setText("Xin chào, " + username + "!");
        userRoleLabel.setText("Vai trò: " + role);

        hideAllPanels();
        if ("BIDDER".equalsIgnoreCase(role)) {
            bidderPanel.setVisible(true);
            bidderPanel.setManaged(true);
        } else if ("SELLER".equalsIgnoreCase(role)) {
            sellerPanel.setVisible(true);
            sellerPanel.setManaged(true);
        } else if ("ADMIN".equalsIgnoreCase(role)) {
            adminPanel.setVisible(true);
            adminPanel.setManaged(true);
        }

        loadItemList();
    }

    private void hideAllPanels() {
        if (bidderPanel != null) {
            bidderPanel.setVisible(false);
            bidderPanel.setManaged(false);
        }
        if (sellerPanel != null) {
            sellerPanel.setVisible(false);
            sellerPanel.setManaged(false);
        }
        if (adminPanel != null) {
            adminPanel.setVisible(false);
            adminPanel.setManaged(false);
        }
    }

    private void loadItemList() {
        if (client == null || !client.isConnected()) {
            showError("Client khong kha dung!");
            return;
        }

        client.sendRequestWithTimeout(new GetItemsRequest(), response -> {
            Platform.runLater(() -> handleGetItemsResponse(response));
        }, TIMEOUT_SECONDS);
    }

    private void handleGetItemsResponse(Object response) {
        if (response instanceof GetItemsResponse getItemsResponse) {
            MainApp.replaceCachedItems(getItemsResponse.items());
            loadAuctionList();
        } else if (response instanceof ErrorResponse error) {
            showError(error.message());
        } else {
            showError("Phan hoi danh sach san pham khong hop le!");
        }
    }

    private void loadAuctionList() {
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }

        client.sendRequestWithTimeout(new GetAuctionsRequest(), response -> {
            Platform.runLater(() -> handleGetAuctionsResponse(response));
        }, TIMEOUT_SECONDS);
    }

    private void handleGetAuctionsResponse(Object response) {
        if (response instanceof GetAuctionsResponse getAuctionsResponse) {
            allAuctions = new ArrayList<>(getAuctionsResponse.auctions());
            applyLocalFilters();
        } else if (response instanceof ErrorResponse error) {
            showError(error.message());
        } else {
            showError("Phản hồi danh sách phiên đấu giá không hợp lệ!");
        }
    }

    private void applyLocalFilters() {
        if (allAuctions == null) {
            updateTableView(List.of());
            return;
        }

        String query = searchField == null ? "" : searchField.getText().trim().toLowerCase();
        String status = statusFilterComboBox == null ? "ALL" : statusFilterComboBox.getValue();

        List<Auction> filtered = allAuctions.stream()
                .filter(auction -> status == null
                        || "ALL".equals(status)
                        || auction.getStatus().toString().equalsIgnoreCase(status))
                .filter(auction -> matchesSearch(auction, query))
                .toList();

        updateTableView(filtered);
    }

    private boolean matchesSearch(Auction auction, String query) {
        if (query == null || query.isEmpty()) {
            return true;
        }

        Item item = MainApp.getCachedItem(auction.getItemId());
        String itemName = item != null ? item.getName().toLowerCase() : "";
        String auctionId = auction.getId() == null ? "" : auction.getId().toString();
        String itemId = auction.getItemId() == null ? "" : auction.getItemId().toString();

        return itemName.contains(query) || auctionId.contains(query) || itemId.contains(query);
    }

    private void updateTableView(List<Auction> auctions) {
        ObservableList<AuctionRow> rows = FXCollections.observableArrayList();

        for (Auction auction : auctions) {
            Item item = MainApp.getCachedItem(auction.getItemId());
            String itemName = item != null ? item.getName() : "Item #" + auction.getItemId();
            String timeText = auction.getEndTime() == null
                    ? "N/A"
                    : auction.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm dd/MM"));

            rows.add(new AuctionRow(
                    auction.getId() == null ? "N/A" : auction.getId().toString(),
                    itemName,
                    String.format("%.0f", getCurrentPrice(auction)),
                    formatMinStep(auction),
                    timeText,
                    auction.getStatus().toString(),
                    auction
            ));
        }

        auctionTable.setItems(rows);
    }

    private void updateDetailPanel(AuctionRow row) {
        selectedAuction = row.getAuction();
        if (selectedAuction == null) {
            return;
        }

        Item item = MainApp.getCachedItem(selectedAuction.getItemId());
        if (item != null) {
            detailProductName.setText(item.getName());
            detailDescription.setText(item.getDescription());
        } else {
            detailProductName.setText("Item #" + selectedAuction.getItemId());
            detailDescription.setText("Client chưa có chi tiết Item này trong phiên hiện tại");
        }

        startPriceLabel.setText(String.format("%.0f VND", selectedAuction.getStartingPrice()));
        totalBidsLabel.setText(String.format("%.0f VND", getCurrentPrice(selectedAuction)));
        if (minStepDetailLabel != null) {
            minStepDetailLabel.setText(formatMinStep(selectedAuction));
        }
        updateBidHistory(selectedAuction);
    }

    private void updateBidHistory(Auction auction) {
        if (bidHistoryListView == null) {
            return;
        }

        bidHistoryListView.getItems().clear();
        if (auction.getBids() == null || auction.getBids().isEmpty()) {
            return;
        }

        for (Bid bid : auction.getBids()) {
            bidHistoryListView.getItems().add("User " + bid.getBidderId() + " - " + bid.getAmount() + " VND");
        }
    }

    private double getCurrentPrice(Auction auction) {
        Bid highestBid = auction.getHighestBid();
        if (highestBid != null) {
            return highestBid.getAmount();
        }
        return auction.getStartingPrice();
    }

    private double getMinStep(Auction auction) {
        return auction.getMinStep();
    }

    private String formatMinStep(Auction auction) {
        double minStep = getMinStep(auction);
        return minStep > 0 ? String.format("%.0f VND", minStep) : "N/A";
    }

    private void watchAuction(Auction auction) {
        if (client == null || !client.isConnected() || auction == null || auction.getId() == null) {
            return;
        }

        client.sendRequestWithTimeout(new WatchAuctionRequest(auction.getId()), response -> {
            if (response instanceof ErrorResponse error) {
                Platform.runLater(() -> showError(error.message()));
            }
        }, TIMEOUT_SECONDS);
    }

    private void handleServerPush(Object response) {
        if (response instanceof BidUpdateResponse update) {
            Platform.runLater(() -> {
                if (selectedAuction != null && selectedAuction.getId().equals(update.getAuctionId())) {
                    showInfo("Cập nhật đấu giá", "Auction #" + update.getAuctionId()
                            + " có giá mới: " + update.getNewPrice() + " VND");
                }
                loadAuctionList();
            });
        } else if (response instanceof AutoBidOutbidResponse outbid) {
            handleAutoBidOutbidResponse(outbid.getCurrentPrice());
        }
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        MainApp.setCurrentUser(null);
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

    @FXML
    private void handleCreateItem(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/create-item-dialog.fxml"));
            Parent root = loader.load();

            CreateItemDialogController controller = loader.getController();
            controller.setOnSuccessCallback(this::loadItemList);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Tạo sản phẩm mới");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Lỗi tải dialog tạo sản phẩm!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCreateAuction(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/create-auction-dialog.fxml"));
            Parent root = loader.load();

            CreateAuctionDialogController controller = loader.getController();
            controller.setCurrentUsername(currentUsername);
            controller.setOnSuccessCallback(this::loadAuctionList);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Tạo phiên đấu giá");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Lỗi tải dialog tạo phiên đấu giá!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handlePlaceBid(ActionEvent event) {
        if (selectedAuction == null) {
            showError("Vui lòng chọn phiên đấu giá!");
            return;
        }
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }

        String bidAmount = bidAmountField.getText().trim();
        if (bidAmount.isEmpty()) {
            showError("Vui lòng nhập số tiền!");
            return;
        }

        try {
            double amount = Double.parseDouble(bidAmount);
            if (amount <= 0) {
                showError("Gia dat phai lon hon 0!");
                return;
            }

            client.sendRequestWithTimeout(new PlaceBidRequest(selectedAuction.getId(), amount), response -> {
                Platform.runLater(() -> handlePlaceBidResponse(response));
            }, TIMEOUT_SECONDS);
        } catch (NumberFormatException e) {
            showError("Gía không hợp lệ!");
        }
    }

    private void handlePlaceBidResponse(Object response) {
        if (response instanceof SuccessResponse success) {
            showInfo("Thành công", success.message());
            bidAmountField.clear();
            loadAuctionList();
        } else if (response instanceof ErrorResponse error) {
            showError("Đặt giá thất bại: " + error.message());
        } else {
            showError("Phản hồi đặt giá không hợp lệ!");
        }
    }

    private void syncAutoBidUI() {
        if (selectedAuction == null || autoBidToggleButton == null || maxPriceField == null) {
            return;
        }

        Long auctionId = selectedAuction.getId();
        if (localAutoBids.containsKey(auctionId)) {
            // Đã bật
            autoBidToggleButton.setText("Tắt Auto-bid");
            autoBidToggleButton.setStyle("-fx-background-color: #ffcccb; -fx-cursor: hand;");
            maxPriceField.setText(String.valueOf(localAutoBids.get(auctionId)));
            maxPriceField.setDisable(true);
        } else {
            // Chưa bật
            autoBidToggleButton.setText("Bật Auto-bid");
            autoBidToggleButton.setStyle("-fx-background-color: #ffd700; -fx-cursor: hand;");
            maxPriceField.clear();
            maxPriceField.setDisable(false);
        }
    }

    @FXML
    private void onToggleAutoBidClicked() {
        if (selectedAuction == null) {
            showError("Vui lòng chọn một phiên đấu giá!");
            return;
        }

        Long auctionId = selectedAuction.getId();
        boolean isCurrentlyOn = localAutoBids.containsKey(auctionId);

        if (isCurrentlyOn) {
            // Muốn tắt
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Xác nhận tắt Auto-bid");
            confirm.setHeaderText(null);
            confirm.setContentText("Bạn có chắc chắn muốn tắt tính năng Auto-bid cho phiên đấu giá này không?");

            confirm.showAndWait().ifPresent(res -> {
                if (res == ButtonType.OK) {
                    client.sendRequestWithTimeout(new SetAutoBidRequest(auctionId, 0.0), response -> {
                        Platform.runLater(() -> {
                            if (response instanceof SuccessResponse success) {
                                showInfo("Thành công", success.message());
                                localAutoBids.remove(auctionId);
                                syncAutoBidUI();
                            } else if (response instanceof ErrorResponse error) {
                                showError("Tắt Auto-bid thất bại: " + error.message());
                            }
                        });
                    }, TIMEOUT_SECONDS);
                }
            });
        } else {
            // Muốn bật
            try {
                double maxPrice = Double.parseDouble(maxPriceField.getText());

                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Xác nhận bật Auto-bid");
                confirm.setHeaderText(null);
                confirm.setContentText("Bạn có chắc chắn muốn hệ thống tự động đặt giá thay bạn,\n"
                        + "với mức giá tối đa là " + maxPrice + " VND không?");

                confirm.showAndWait().ifPresent(res -> {
                    if (res == ButtonType.OK) {
                        client.sendRequestWithTimeout(new SetAutoBidRequest(auctionId, maxPrice), response -> {
                            Platform.runLater(() -> {
                                if (response instanceof SuccessResponse success) {
                                    showInfo("Thành công", success.message());
                                    localAutoBids.put(auctionId, maxPrice);
                                    syncAutoBidUI();
                                } else if (response instanceof ErrorResponse error) {
                                    showError("Bật Auto-bid thất bại: " + error.message());
                                }
                            });
                        }, TIMEOUT_SECONDS);
                    }
                });
            } catch (NumberFormatException e) {
                showError("Vui lòng nhập một số hợp lệ cho giá tối đa.");
            }
        }
    }

    public void handleAutoBidOutbidResponse(double currentPrice) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Thông báo Auto-bid");
            alert.setHeaderText("Đã có người trả giá cao hơn!");
            alert.setContentText("Giá hiện tại (" + currentPrice + ") đã vượt qua mức giá tối đa bạn cài đặt.\n"
                    + "Bạn có muốn đặt lại Auto-bid không?");

            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    // Họ muốn đặt lại, chỉ cần bỏ Disable và focus
                    maxPriceField.setDisable(false);
                    maxPriceField.requestFocus();
                } else {
                    // Nếu họ bấm Cancel hoặc đóng, thì xóa khỏi map
                    if (selectedAuction != null) {
                        localAutoBids.remove(selectedAuction.getId());
                        syncAutoBidUI();
                    }
                }
            });
        });
    }

    @FXML
    private void handleDeleteAuction(ActionEvent event) {
        showError("Server hien chua ho tro request xoa/huy phien dau gia.");
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        applyLocalFilters();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static class AuctionRow {
        private final SimpleStringProperty id;
        private final SimpleStringProperty name;
        private final SimpleStringProperty currentPrice;
        private final SimpleStringProperty minStep;
        private final SimpleStringProperty time;
        private final SimpleStringProperty status;
        private final Auction auction;

        public AuctionRow(String id, String name, String currentPrice,
                          String minStep, String time, String status, Auction auction) {
            this.id = new SimpleStringProperty(id);
            this.name = new SimpleStringProperty(name);
            this.currentPrice = new SimpleStringProperty(currentPrice);
            this.minStep = new SimpleStringProperty(minStep);
            this.time = new SimpleStringProperty(time);
            this.status = new SimpleStringProperty(status);
            this.auction = auction;
        }

        public SimpleStringProperty idProperty() {
            return id;
        }

        public SimpleStringProperty nameProperty() {
            return name;
        }

        public SimpleStringProperty currentPriceProperty() {
            return currentPrice;
        }

        public SimpleStringProperty minStepProperty() {
            return minStep;
        }

        public SimpleStringProperty timeProperty() {
            return time;
        }

        public SimpleStringProperty statusProperty() {
            return status;
        }

        public Auction getAuction() {
            return auction;
        }
    }
}
