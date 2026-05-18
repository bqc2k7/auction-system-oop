package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetAuctionsRequest;
import com.auction.network.dto.GetAuctionsResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.CancelAuctionRequest;
import com.auction.network.dto.NotificationResponse;
import com.auction.network.dto.PlaceBidRequest;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    @FXML private TableColumn<AuctionRow, String> leaderColumn;
    @FXML private TableColumn<AuctionRow, String> minStepColumn;
    @FXML private TableColumn<AuctionRow, String> timeColumn;
    @FXML private TableColumn<AuctionRow, String> statusColumn;

    @FXML private Label detailProductName;
    @FXML private Label detailDescription;
    @FXML private Label startPriceLabel;
    @FXML private Label currentPriceDetailLabel;
    @FXML private Label minStepDetailLabel;

    @FXML private VBox bidderPanel;
    @FXML private VBox sellerPanel;
    @FXML private VBox adminPanel;

    @FXML private ListView<String> bidHistoryListView;
    @FXML private TextField bidAmountField;

    private String currentUsername;
    private String currentRole;
    private Client client;
    private Auction selectedAuction;
    private Long selectedAuctionId;
    private Long watchedAuctionId;
    private boolean restoringAuctionSelection;
    private SellerAuctionManagementController sellerAuctionManagementController;
    private final Map<Long, String> auctionDisplayIds = new HashMap<>();
    private Map<Long, String> selectedBidderNamesById = Map.of();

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
        leaderColumn.setCellValueFactory(cellData -> cellData.getValue().leaderProperty());
        minStepColumn.setCellValueFactory(cellData -> cellData.getValue().minStepProperty());
        timeColumn.setCellValueFactory(cellData -> cellData.getValue().timeProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

        if (auctionTable != null) {
            auctionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) {
                    updateDetailPanel(newVal);
                    watchAuction(newVal.getAuction());
                } else if (!restoringAuctionSelection) {
                    clearDetailContext();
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
            List<AuctionSummary> auctionSummaries = new ArrayList<>(getAuctionsResponse.auctions());
            allAuctionSummaries = auctionSummaries;
            rebuildAuctionDisplayIds(auctionSummaries);
            applyLocalFilters();
            syncSellerAuctionDialog(auctionSummaries);
        } else if (response instanceof ErrorResponse error) {
            showError(error.message());
        } else {
            showError("Phản hồi danh sách phiên đấu giá không hợp lệ!");
        }
    }

    private List<AuctionSummary> allAuctionSummaries = new ArrayList<>();

    private void rebuildAuctionDisplayIds(List<AuctionSummary> auctionSummaries) {
        auctionDisplayIds.clear();
        if (auctionSummaries == null || auctionSummaries.isEmpty()) {
            return;
        }

        List<Auction> sortedAuctions = auctionSummaries.stream()
                .map(AuctionSummary::auction)
                .filter(auction -> auction != null && auction.getId() != null)
                .sorted(Comparator.comparing(Auction::getId))
                .toList();

        for (int index = 0; index < sortedAuctions.size(); index++) {
            auctionDisplayIds.put(sortedAuctions.get(index).getId(), String.valueOf(index + 1));
        }
    }

    private void applyLocalFilters() {
        if (allAuctionSummaries == null) {
            updateTableView(List.of());
            return;
        }

        String query = searchField == null ? "" : searchField.getText().trim().toLowerCase();
        String status = statusFilterComboBox == null ? "ALL" : statusFilterComboBox.getValue();

        List<AuctionSummary> filtered = allAuctionSummaries.stream()
                .filter(summary -> summary != null && summary.auction() != null)
                .filter(summary -> status == null
                        || "ALL".equals(status)
                        || summary.auction().getStatus().toString().equalsIgnoreCase(status))
                .filter(summary -> matchesSearch(summary.auction(), query))
                .toList();

        updateTableView(filtered);
    }

    private boolean matchesSearch(Auction auction, String query) {
        if (query == null || query.isEmpty()) {
            return true;
        }

        Item item = MainApp.getCachedItem(auction.getItemId());
        String itemName = item != null ? item.getName().toLowerCase() : "";
        String auctionId = getAuctionDisplayId(auction).toLowerCase();
        String itemId = auction.getItemId() == null ? "" : auction.getItemId().toString();

        return itemName.contains(query) || auctionId.contains(query) || itemId.contains(query);
    }

    private void updateTableView(List<AuctionSummary> auctionSummaries) {
        ObservableList<AuctionRow> rows = FXCollections.observableArrayList();

        for (AuctionSummary summary : auctionSummaries) {
            Auction auction = summary.auction();
            Item item = MainApp.getCachedItem(auction.getItemId());
            String itemName = item != null ? item.getName() : "Item #" + auction.getItemId();
            String timeText = auction.getEndTime() == null
                    ? "N/A"
                    : auction.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm dd/MM"));

            rows.add(new AuctionRow(
                    getAuctionDisplayId(auction),
                    itemName,
                    MoneyFormatter.format(summary.currentAmount()),
                    formatLeader(summary),
                    formatMinStep(auction),
                    timeText,
                    auction
            ));
        }

        // Guard cả setItems lẫn restore: setItems() trigger selection listener với newVal=null,
        // nếu không có flag thì clearDetailContext() sẽ reset selectedAuctionId trước khi restore.
        restoringAuctionSelection = true;
        try {
            auctionTable.setItems(rows);
            restoreSelectedAuction(rows);
        } finally {
            restoringAuctionSelection = false;
        }
    }

    private void restoreSelectedAuction(List<AuctionRow> rows) {
        if (auctionTable == null) {
            return;
        }
        // Ghi chú: restoringAuctionSelection đã được set bởi updateTableView (caller),
        // không cần quản lý flag ở đây nữa.
        if (selectedAuctionId == null) {
            auctionTable.getSelectionModel().clearSelection();
            clearDetailContext();
            return;
        }

        for (AuctionRow row : rows) {
            Auction auction = row.getAuction();
            if (auction != null && selectedAuctionId.equals(auction.getId())) {
                auctionTable.getSelectionModel().select(row);
                updateDetailPanel(row);
                // Đảm bảo watch vẫn còn hiệu lực sau khi rebuild table
                // (watchAuction tự bỏ qua nếu đã watch auction này rồi)
                watchAuction(auction);
                return;
            }
        }

        auctionTable.getSelectionModel().clearSelection();
        clearDetailContext();
    }


    private void syncSellerAuctionDialog(List<AuctionSummary> auctionSummaries) {
        if (sellerAuctionManagementController == null) {
            return;
        }
        Long selectedDialogAuctionId = sellerAuctionManagementController.getSelectedAuctionId();
        sellerAuctionManagementController.updateSummaries(auctionSummaries);
        if (selectedDialogAuctionId != null
                && sellerAuctionManagementController.isShowingAuction(selectedDialogAuctionId)) {
            sellerAuctionManagementController.selectAuction(selectedDialogAuctionId);
        } else {
            sellerAuctionManagementController.clearSelection();
        }
    }

    private void updateDetailPanel(AuctionRow row) {
        selectedAuction = row != null ? row.getAuction() : null;
        selectedAuctionId = selectedAuction != null ? selectedAuction.getId() : null;
        if (selectedAuction == null) {
            clearDetailContext();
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

        startPriceLabel.setText(MoneyFormatter.formatVnd(selectedAuction.getStartingPrice()));
        currentPriceDetailLabel.setText(MoneyFormatter.formatVnd(getCurrentPrice(selectedAuction)));
        if (minStepDetailLabel != null) {
            minStepDetailLabel.setText(formatMinStep(selectedAuction));
        }
        updateBidderNames(selectedAuction);
        updateBidHistory(selectedAuction);
    }

    private void clearDetailContext() {
        selectedAuction = null;
        selectedAuctionId = null;
        watchedAuctionId = null;
        detailProductName.setText("");
        detailDescription.setText("");
        selectedBidderNamesById = Map.of();
        startPriceLabel.setText("");
        currentPriceDetailLabel.setText("");
        if (minStepDetailLabel != null) {
            minStepDetailLabel.setText("");
        }
        if (bidHistoryListView != null) {
            bidHistoryListView.getItems().clear();
        }
    }


    private void updateBidderNames(Auction auction) {
        selectedBidderNamesById = allAuctionSummaries.stream()
                .filter(summary -> summary.auction() != null
                        && summary.auction().getId() != null
                        && summary.auction().getId().equals(auction.getId()))
                .findFirst()
                .map(summary -> summary.bidderNamesById() == null ? Map.<Long, String>of() : summary.bidderNamesById())
                .orElse(Map.of());
    }

    private void updateBidHistory(Auction auction) {
        if (bidHistoryListView == null) {
            return;
        }

        bidHistoryListView.getItems().clear();
        if (auction.getBids() == null || auction.getBids().isEmpty()) {
            return;
        }

        auction.getBids().stream()
                .sorted(Comparator.comparing(Bid::getTime, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .forEach(bid -> bidHistoryListView.getItems().add(
                        formatBidderName(bid.getBidderId()) + " - " + MoneyFormatter.formatVnd(bid.getAmount())
                ));
    }

    private String formatBidderName(Long bidderId) {
        if (bidderId == null) {
            return "User";
        }
        String bidderName = selectedBidderNamesById.get(bidderId);
        return bidderName != null && !bidderName.isBlank() ? bidderName : "User " + bidderId;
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
        return minStep > 0 ? MoneyFormatter.formatVnd(minStep) : "N/A";
    }

    private String getAuctionDisplayId(Auction auction) {
        if (auction == null || auction.getId() == null) {
            return "N/A";
        }
        return auctionDisplayIds.getOrDefault(auction.getId(), "N/A");
    }

    private String formatLeader(AuctionSummary summary) {
        if (summary.highestBidderName() != null && !summary.highestBidderName().isBlank()) {
            return summary.highestBidderName();
        }
        if (summary.highestBidderId() != null) {
            return "User " + summary.highestBidderId();
        }
        return "--";
    }

    private void watchAuction(Auction auction) {
        if (client == null || !client.isConnected() || auction == null || auction.getId() == null) {
            return;
        }
        if (auction.getId().equals(watchedAuctionId)) {
            return;
        }

        client.sendRequestWithTimeout(new WatchAuctionRequest(auction.getId()), response -> {
            if (response instanceof ErrorResponse error) {
                Platform.runLater(() -> showError(error.message()));
                return;
            }
            watchedAuctionId = auction.getId();
        }, TIMEOUT_SECONDS);
    }

    private void handleServerPush(Object response) {
        if (response instanceof BidUpdateResponse) {
            // Chỉ cần reload danh sách auction — items không thay đổi khi có bid mới.
            // Gọi trực tiếp loadAuctionList() thay vì loadItemList() để tránh tạo chain
            // 2 request (GetItems → GetAuctions) gây rối thứ tự pendingRequests queue.
            Platform.runLater(this::loadAuctionList);
        } else if (response instanceof AuctionUpdateResponse auctionUpdate) {
            String eventType = auctionUpdate.eventType();
            if ("CREATED".equals(eventType) || "DELETED".equals(eventType)) {
                // Auction mới tạo hoặc xoá → cần reload cả items lẫn auctions
                Platform.runLater(this::loadItemList);
            } else {
                // STATUS_CHANGED, UPDATED → chỉ cần reload auctions
                Platform.runLater(this::loadAuctionList);
            }
        } else if (response instanceof NotificationResponse notification) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle(notification.title());
                alert.setHeaderText(null);
                alert.setContentText(notification.message());
                alert.showAndWait();

                if (notification.forceLogout()) {
                    performLogout();
                }
            });
        }
    }

    private void performLogout() {
        MainApp.resetClientSession();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/auction/client/view/login-view.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) userInfoLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Auction System - Login");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        performLogout();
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
            controller.setAssignedItemIds(getAssignedItemIds());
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

    private Set<Long> getAssignedItemIds() {
        Set<Long> assignedItemIds = new HashSet<>();
        for (AuctionSummary summary : allAuctionSummaries) {
            if (summary.auction() != null && summary.auction().getItemId() != null) {
                assignedItemIds.add(summary.auction().getItemId());
            }
        }
        return assignedItemIds;
    }

    private List<Item> getOwnedCachedItems() {
        if (MainApp.getCurrentUser() == null || MainApp.getCurrentUser().getId() == null) {
            return List.of();
        }
        Long currentUserId = MainApp.getCurrentUser().getId();
        return MainApp.getCachedItems().stream()
                .filter(item -> currentUserId.equals(item.getOwnerId()))
                .toList();
    }

    @FXML
    private void handleManageItems(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/seller-item-management-dialog.fxml"));
            Parent root = loader.load();

            SellerItemManagementController controller = loader.getController();
            controller.setup(getOwnedCachedItems(), getAssignedItemIds(), this::loadItemList);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quan ly san pham");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Loi tai man hinh quan ly san pham!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleManageAuctions(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/seller-auction-management-dialog.fxml"));
            Parent root = loader.load();

            SellerAuctionManagementController controller = loader.getController();
            sellerAuctionManagementController = controller;
            Set<Long> sellerItemIds = new HashSet<>();
            for (Item item : getOwnedCachedItems()) {
                if (item.getId() != null) {
                    sellerItemIds.add(item.getId());
                }
            }
            controller.setup(allAuctionSummaries, sellerItemIds, this::loadItemList);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quan ly Auction");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.setOnHidden(e -> sellerAuctionManagementController = null);
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Loi tai man hinh quan ly Auction!");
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

            double minimumBid = selectedAuction.getHighestBid() == null
                    ? selectedAuction.getStartingPrice()
                    : getCurrentPrice(selectedAuction) + getMinStep(selectedAuction);
            if (amount < minimumBid) {
                showError("Gia dat toi thieu la " + MoneyFormatter.formatVnd(minimumBid) + "!");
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
        if (response instanceof SuccessResponse) {
            bidAmountField.clear();
            // KHÔNG gọi loadAuctionList() ở đây.
            // Server sẽ push BidUpdateResponse đến tất cả client đang watch auction này
            // (kể cả bidder vừa đặt giá), và handleServerPush() sẽ tự trigger refresh.
            // Gọi thêm ở đây sẽ tạo double-refresh race condition làm rối pendingRequests queue.
        } else if (response instanceof ErrorResponse error) {
            showError("Đặt giá thất bại: " + error.message());
        } else {
            showError("Phản hồi đặt giá không hợp lệ!");
        }
    }

    @FXML
    private void handleDeleteAuction(ActionEvent event) {
        if (selectedAuction == null) {
            showError("Vui lòng chọn phiên đấu giá cần hủy!");
            return;
        }
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }

        client.sendRequestWithTimeout(new CancelAuctionRequest(selectedAuction.getId()), response -> {
            Platform.runLater(() -> {
                if (response instanceof SuccessResponse) {
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Thành công");
                    alert.setHeaderText(null);
                    alert.setContentText("Đã hủy phiên đấu giá thành công!");
                    alert.showAndWait();
                    // Bảng sẽ tự update nhờ push notification từ server
                } else if (response instanceof ErrorResponse error) {
                    showError("Lỗi: " + error.message());
                } else {
                    showError("Phản hồi không hợp lệ!");
                }
            });
        }, TIMEOUT_SECONDS);
    }

    @FXML
    private void handleManageUsers(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/admin-user-management-dialog.fxml"));
            Parent root = loader.load();

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quản lý người dùng");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Lỗi tải màn hình quản lý người dùng!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        applyLocalFilters();
    }

    @FXML
    private void handleRefreshAuctions(ActionEvent event) {
        loadAuctionList();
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
        private final SimpleStringProperty leader;
        private final SimpleStringProperty minStep;
        private final SimpleStringProperty time;
        private final SimpleStringProperty status;
        private final Auction auction;

        public AuctionRow(String id, String name, String currentPrice,
                          String leader, String minStep, String time, Auction auction) {
            this.id = new SimpleStringProperty(id);
            this.name = new SimpleStringProperty(name);
            this.currentPrice = new SimpleStringProperty(currentPrice);
            this.leader = new SimpleStringProperty(leader);
            this.minStep = new SimpleStringProperty(minStep);
            this.time = new SimpleStringProperty(time);
            this.status = new SimpleStringProperty(auction.getStatus().toString());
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

        public SimpleStringProperty leaderProperty() {
            return leader;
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
