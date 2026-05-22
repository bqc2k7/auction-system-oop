package com.auction.client.controller;

import com.auction.client.AuctionDisplayIds;
import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.SceneNavigator;
import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetAuctionsRequest;
import com.auction.network.dto.GetAuctionsResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.CancelAuctionRequest;
import com.auction.network.dto.NotificationResponse;
import com.auction.network.dto.PlaceBidRequest;
import com.auction.network.dto.SetAutoBidRequest;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.WatchAuctionRequest;
import com.auction.util.AppConstant;
import com.auction.util.BidIncrementUtil;
import javafx.animation.PauseTransition;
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
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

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
    private static final int UI_REFRESH_DELAY_MS = 200;
    private static final int STATUS_BADGE_SPACING = 6;
    private static final int MONEY_TOOLTIP_DELAY_MS = 1000;
    private static final double BID_HISTORY_DOT_RADIUS = 4.0;
    private static final double BID_HISTORY_LEFT_GROUP_SPACING = 8.0;
    private static final double BID_HISTORY_RIGHT_GROUP_SPACING = 6.0;
    private static final double BID_HISTORY_ROW_SPACING = 10.0;

    @FXML private Label userInfoLabel;
    @FXML private Label userRoleLabel;
    @FXML private HBox menuDashboardLabel;
    @FXML private HBox menuSellerItemsLabel;
    @FXML private HBox menuSellerAuctionsLabel;
    @FXML private HBox menuAdminUsersLabel;
    @FXML private Label menuAdminUsersTextLabel;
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
    @FXML private LineChart<Number, Number> priceBidLineChart;
    @FXML private NumberAxis bidCountAxis;
    @FXML private NumberAxis priceAxis;

    @FXML private VBox bidderPanel;
    @FXML private VBox sellerPanel;
    @FXML private VBox adminPanel;

    @FXML private VBox bidHistoryContainer;
    @FXML private TextField bidAmountField;
    @FXML private TextField maxPriceField;
    @FXML private Button autoBidToggleButton;

    private String currentUsername;
    private String currentRole;
    private Client client;
    private Auction selectedAuction;
    private final Map<Long, Double> localAutoBids = new HashMap<>();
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

        configureAuctionTableColumns();
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeAll("status-running", "status-finished", "status-canceled",
                        "status-open", "status-paid");
                if (empty || status == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                Label dot = new Label("●");
                dot.getStyleClass().add("status-dot");

                Label text = new Label(formatStatusText(status));
                text.getStyleClass().add("status-text");

                HBox badge = new HBox(STATUS_BADGE_SPACING, dot, text);
                badge.setAlignment(Pos.CENTER_LEFT);
                badge.getStyleClass().addAll("status-badge", statusStyleClass(status));

                setText(null);
                setGraphic(badge);
            }
        });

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

        userInfoLabel.setText(username);
        userRoleLabel.setText(formatRoleHeader(role));

        hideAllPanels();
        showMenuForRole(role);
        setDashboardMenuActive();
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

    private String formatRoleHeader(String role) {
        return switch (role == null ? "" : role.toUpperCase()) {
            case "SELLER" -> "BÁN HÀNG: seller";
            case "ADMIN" -> "QUẢN TRỊ: admin";
            case "BIDDER" -> "ĐẤU GIÁ: bidder";
            default -> "VAI TRÒ: " + role;
        };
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
        if (menuSellerItemsLabel != null) {
            menuSellerItemsLabel.setVisible(false);
            menuSellerItemsLabel.setManaged(false);
        }
        if (menuSellerAuctionsLabel != null) {
            menuSellerAuctionsLabel.setVisible(false);
            menuSellerAuctionsLabel.setManaged(false);
        }
        if (menuAdminUsersLabel != null) {
            menuAdminUsersLabel.setVisible(false);
            menuAdminUsersLabel.setManaged(false);
        }
    }

    private void showMenuForRole(String role) {
        if (menuDashboardLabel != null) {
            menuDashboardLabel.setVisible(true);
            menuDashboardLabel.setManaged(true);
        }
        if ("SELLER".equalsIgnoreCase(role)) {
            if (menuSellerItemsLabel != null) {
                menuSellerItemsLabel.setVisible(true);
                menuSellerItemsLabel.setManaged(true);
            }
            if (menuSellerAuctionsLabel != null) {
                menuSellerAuctionsLabel.setVisible(true);
                menuSellerAuctionsLabel.setManaged(true);
            }
        } else if ("ADMIN".equalsIgnoreCase(role)) {
            if (menuAdminUsersLabel != null) {
                menuAdminUsersLabel.setVisible(true);
                menuAdminUsersLabel.setManaged(true);
            }
        }
    }

    private void setDashboardMenuActive() {
        if (menuDashboardLabel != null && !menuDashboardLabel.getStyleClass().contains("active")) {
            menuDashboardLabel.getStyleClass().add("active");
        }
        if (menuSellerItemsLabel != null) {
            menuSellerItemsLabel.getStyleClass().remove("active");
        }
        if (menuSellerAuctionsLabel != null) {
            menuSellerAuctionsLabel.getStyleClass().remove("active");
        }
        if (menuAdminUsersLabel != null) {
            menuAdminUsersLabel.getStyleClass().remove("active");
        }
    }

    private void configureAuctionTableColumns() {
        idColumn.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        currentPriceColumn.setCellValueFactory(cellData -> cellData.getValue().currentPriceProperty());
        currentPriceColumn.setCellFactory(column -> createTooltipCell(AuctionRow::getCurrentPriceTooltip));
        leaderColumn.setCellValueFactory(cellData -> cellData.getValue().leaderProperty());
        minStepColumn.setCellValueFactory(cellData -> cellData.getValue().minStepProperty());
        minStepColumn.setCellFactory(column -> createTooltipCell(AuctionRow::getMinStepTooltip));
        timeColumn.setCellValueFactory(cellData -> cellData.getValue().timeProperty());
    }

    private TableCell<AuctionRow, String> createTooltipCell(
            java.util.function.Function<AuctionRow, Tooltip> tooltipGetter
    ) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setText(null);
                    setTooltip(null);
                    return;
                }
                AuctionRow row = (AuctionRow) getTableRow().getItem();
                setText(item);
                setTooltip(tooltipGetter.apply(row));
            }
        };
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
        auctionDisplayIds.putAll(AuctionDisplayIds.buildFromSummaries(auctionSummaries));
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
                    summary.currentAmount(),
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
        sellerAuctionManagementController.updateDisplayIds(auctionDisplayIds);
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

        startPriceLabel.setText(MoneyFormatter.formatCompactVnd(selectedAuction.getStartingPrice()));
        startPriceLabel.setTooltip(createMoneyTooltip(MoneyFormatter.formatVnd(selectedAuction.getStartingPrice())));
        currentPriceDetailLabel.setText(MoneyFormatter.formatCompactVnd(getCurrentPrice(selectedAuction)));
        currentPriceDetailLabel.setTooltip(
                createMoneyTooltip(MoneyFormatter.formatVnd(getCurrentPrice(selectedAuction)))
        );
        if (minStepDetailLabel != null) {
            double minStep = getMinStep(selectedAuction);
            String minStepText = minStep > 0 ? MoneyFormatter.formatCompactVnd(minStep) : "N/A";
            minStepDetailLabel.setText(minStepText);
            minStepDetailLabel.setTooltip(minStep > 0 ? createMoneyTooltip(MoneyFormatter.formatVnd(minStep)) : null);
        }
        updateBidderNames(selectedAuction);
        updateBidHistory(selectedAuction);
        updatePriceBidChart(selectedAuction);
        syncAutoBidUI(); // Đảm bảo nút Bật/Tắt luôn đúng trạng thái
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
        if (bidHistoryContainer != null) {
            bidHistoryContainer.getChildren().clear();
        }
        clearPriceBidChart();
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

    private Label createBidHistoryPlaceholder() {
        Label placeholder = new Label("Chưa có lượt đặt giá nào");
        placeholder.getStyleClass().add("bid-history-empty");
        return placeholder;
    }

    private HBox createBidHistoryRow(Bid bid, boolean topBid, boolean isLast) {
        Circle dot = new Circle(BID_HISTORY_DOT_RADIUS);
        dot.getStyleClass().add("bid-row-dot");

        Label bidderName = new Label(formatBidderName(bid.getBidderId()));
        bidderName.getStyleClass().add("bidder-name");

        HBox leftGroup = new HBox(BID_HISTORY_LEFT_GROUP_SPACING, dot, bidderName);
        leftGroup.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label amountLabel = new Label(MoneyFormatter.formatCompactVnd(bid.getAmount()));
        amountLabel.getStyleClass().add("bid-amount");
        amountLabel.setTooltip(createMoneyTooltip(MoneyFormatter.formatVnd(bid.getAmount())));

        Label unitLabel = new Label("");
        unitLabel.getStyleClass().add("bid-unit");

        HBox rightGroup = new HBox(BID_HISTORY_RIGHT_GROUP_SPACING, amountLabel, unitLabel);
        rightGroup.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(BID_HISTORY_ROW_SPACING, leftGroup, spacer, rightGroup);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("bid-row");
        row.getStyleClass().add(topBid ? "top-bid-row" : "normal-bid-row");
        if (!isLast) {
            row.getStyleClass().add("bid-row-divider");
        }
        return row;
    }

    private void updateBidHistory(Auction auction) {
        if (bidHistoryContainer == null) {
            return;
        }

        bidHistoryContainer.getChildren().clear();

        if (auction.getBids() == null || auction.getBids().isEmpty()) {
            bidHistoryContainer.setAlignment(Pos.CENTER);
            bidHistoryContainer.getChildren().add(createBidHistoryPlaceholder());
            return;
        }

        bidHistoryContainer.setAlignment(Pos.TOP_LEFT);

        List<Bid> sortedBids = auction.getBids().stream()
                .sorted(Comparator.comparing(Bid::getTime, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .toList();

        for (int i = 0; i < sortedBids.size(); i++) {
            Bid bid = sortedBids.get(i);
            boolean isTopBid = i == 0;
            boolean isLast = i == sortedBids.size() - 1;
            bidHistoryContainer.getChildren().add(createBidHistoryRow(bid, isTopBid, isLast));
        }
    }

    private void updatePriceBidChart(Auction auction) {
        if (priceBidLineChart == null || auction == null) {
            return;
        }

        XYChart.Series<Number, Number> series = new XYChart.Series<>();

        List<Bid> bids = auction.getBids() == null ? List.of() : auction.getBids().stream()
                .sorted(Comparator.comparing(Bid::getTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        if (bids.isEmpty()) {
            series.getData().add(new XYChart.Data<>(0, auction.getStartingPrice()));
        } else {
            for (int i = 0; i < bids.size(); i++) {
                Bid bid = bids.get(i);
                series.getData().add(new XYChart.Data<>(i + 1, bid.getAmount()));
            }
        }

        priceBidLineChart.getData().setAll(series);
        Platform.runLater(() -> applyPriceBidTooltips(series));
    }

    private void applyPriceBidTooltips(XYChart.Series<Number, Number> series) {
        for (XYChart.Data<Number, Number> data : series.getData()) {
            Node node = data.getNode();
            if (node == null) {
                continue;
            }
            String tooltipText = "Lượt " + data.getXValue().intValue() + " - Giá "
                    + MoneyFormatter.formatVnd(data.getYValue().doubleValue());
            Tooltip tooltip = new Tooltip(tooltipText);
            tooltip.setShowDelay(Duration.millis(MONEY_TOOLTIP_DELAY_MS));
            Tooltip.install(node, tooltip);
        }
    }

    private void clearPriceBidChart() {
        if (priceBidLineChart != null) {
            priceBidLineChart.getData().clear();
        }
    }

    private String formatBidderName(Long bidderId) {
        if (bidderId == null) {
            return "User";
        }
        String bidderName = selectedBidderNamesById.get(bidderId);
        return bidderName != null && !bidderName.isBlank() ? bidderName : "User " + bidderId;
    }

    private static Tooltip createMoneyTooltip(String text) {
        Tooltip tooltip = new Tooltip(text);
        tooltip.setShowDelay(Duration.millis(MONEY_TOOLTIP_DELAY_MS));
        return tooltip;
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
        return AuctionDisplayIds.resolve(auctionDisplayIds, auction.getId());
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

    private String formatStatusText(String status) {
        return switch (status == null ? "" : status.toUpperCase()) {
            case "RUNNING" -> "RUNNING";
            case "OPEN" -> "OPEN";
            case "PAID" -> "PAID";
            case "FINISHED" -> "FINISHED";
            case "CANCELED" -> "CANCELED";
            default -> status;
        };
    }

    private String statusStyleClass(String status) {
        return switch (status == null ? "" : status.toUpperCase()) {
            case "RUNNING" -> "status-running";
            case "FINISHED" -> "status-finished";
            case "CANCELED" -> "status-canceled";
            case "OPEN" -> "status-open";
            case "PAID" -> "status-paid";
            default -> "status-finished";
        };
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
        } else if (response instanceof AutoBidOutbidResponse outbid) {
            handleAutoBidOutbidResponse(outbid.getAuctionId(), outbid.getCurrentPrice(),
                outbid.getNextBidAmount(), outbid.getMaxAmount(), outbid.isLeader());
        } else if (response instanceof AuctionUpdateResponse auctionUpdate) {
            String eventType = auctionUpdate.eventType();
            if ("CREATED".equals(eventType) || "DELETED".equals(eventType)) {
                // Auction mới tạo hoặc xoá → cần reload cả items lẫn auctions
                Platform.runLater(this::loadItemList);
            } else if ("ANTI_SNIPING_EXTENDED".equals(eventType)) {

                // Auction bị gia hạn → chỉ reload auctions
                Platform.runLater(() -> {
                    loadAuctionList();

                    // Optional: nếu đang xem đúng auction này thì báo cho user
                    if (selectedAuction != null
                        && selectedAuction.getId() != null
                        && selectedAuction.getId().equals(auctionUpdate.auctionId())) {

                        showInfo(
                            "Anti-sniping",
                            "Auction has been extended by " + AppConstant.ANTI_SNIPING_EXTENSION_SECONDS + " seconds."
                        );
                    }
                });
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
            SceneNavigator.switchScenePreserveWindowState(stage, root, "Auction System - Login");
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
        openManageItemsDialog((Node) event.getSource());
    }

    @FXML
    private void handleSellerItemsMenuClick(MouseEvent event) {
        openManageItemsDialog((Node) event.getSource());
    }

    private void openManageItemsDialog(Node ownerNode) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/seller-item-management-dialog.fxml"));
            Parent root = loader.load();

            SellerItemManagementController controller = loader.getController();
            controller.setup(getOwnedCachedItems(), getAssignedItemIds(), this::loadItemList);

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quan ly san pham");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(ownerNode.getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Loi tai man hinh quan ly san pham!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleManageAuctions(ActionEvent event) {
        openManageAuctionsDialog((Node) event.getSource());
    }

    @FXML
    private void handleSellerAuctionsMenuClick(MouseEvent event) {
        openManageAuctionsDialog((Node) event.getSource());
    }

    private void openManageAuctionsDialog(Node ownerNode) {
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
            controller.setup(
                    allAuctionSummaries,
                    sellerItemIds,
                    Map.copyOf(auctionDisplayIds),
                    this::loadItemList
            );

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quan ly Auction");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(ownerNode.getScene().getWindow());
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

    private void syncAutoBidUI() {
        if (selectedAuction == null || autoBidToggleButton == null || maxPriceField == null) {
            return;
        }

        Long auctionId = selectedAuction.getId();
        Double maxPrice = null;
        for (Map.Entry<Long, Double> entry : localAutoBids.entrySet()) {
            if (safeIdEquals(entry.getKey(), auctionId)) {
                maxPrice = entry.getValue();
                break;
            }
        }

        autoBidToggleButton.getStyleClass().removeAll("button-primary", "button-secondary", "button-danger");

        if (maxPrice != null) {
            autoBidToggleButton.setText("Tắt Auto-bid");
            autoBidToggleButton.getStyleClass().add("button-danger");
            maxPriceField.setText(String.valueOf(maxPrice));
            maxPriceField.setDisable(true);
        } else {
            autoBidToggleButton.setText("Bật Auto-bid");
            autoBidToggleButton.getStyleClass().add("button-secondary");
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

        // Kiểm tra an toàn trạng thái hiện tại (dùng safeIdEquals)
        boolean isCurrentlyOn = false;
        for (Long id : localAutoBids.keySet()) {
            if (safeIdEquals(id, auctionId)) {
                isCurrentlyOn = true;
                break;
            }
        }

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
                                if (response instanceof SuccessResponse) {
                                    localAutoBids.keySet().removeIf(id -> safeIdEquals(id, auctionId));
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
                                    // CHỐNG RACE CONDITION:
                                    // Nếu Server báo bị outbid ngay lập tức (OUTBID_IMMEDIATELY),
                                    // ta KHÔNG lưu vào localAutoBids vì Server đã tự xóa nó rồi.
                                    if (!"OUTBID_IMMEDIATELY".equals(success.message())) {
                                        localAutoBids.put(auctionId, maxPrice);
                                        syncAutoBidUI();
                                    } else {
                                        // Đảm bảo local rỗng nếu bị outbid ngay lập tức
                                        localAutoBids.keySet().removeIf(id -> safeIdEquals(id, auctionId));
                                        syncAutoBidUI();
                                    }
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

    private boolean safeIdEquals(Object id1, Object id2) {
        if (id1 == null || id2 == null) {
            return false;
        }
        return String.valueOf(id1).equals(String.valueOf(id2));
    }

    public void handleAutoBidOutbidResponse(Long outbidAuctionId, double currentPrice,
                                           double serverNextBid, double serverMaxAmount, boolean isLeader) {
        Platform.runLater(() -> {
            // Lấy thông tin giá max cũ: ưu tiên từ Server gửi về để tránh lỗi "N/A"
            String maxAmountStr = (serverMaxAmount > 0) ? String.valueOf(serverMaxAmount) : "N/A";

            // Nếu Server không gửi (DTO cũ), mới tìm trong localAutoBids
            if ("N/A".equals(maxAmountStr)) {
                Double oldMax = null;
                for (Map.Entry<Long, Double> entry : localAutoBids.entrySet()) {
                    if (safeIdEquals(entry.getKey(), outbidAuctionId)) {
                        oldMax = entry.getValue();
                        break;
                    }
                }
                if (oldMax != null) {
                    maxAmountStr = String.valueOf(oldMax);
                }
            }

            // Lập tức xóa trạng thái Auto-bid ở bộ nhớ
            localAutoBids.keySet().removeIf(id -> safeIdEquals(id, outbidAuctionId));

            // Nếu đang xem đúng auction bị outbid thì reset UI ngay
            if (selectedAuction != null && safeIdEquals(selectedAuction.getId(), outbidAuctionId)) {
                syncAutoBidUI();

                // Ưu tiên dùng giá tiếp theo từ Server để tránh Race Condition
                double nextBid = serverNextBid;
                if (nextBid <= 0) {
                    double dynamicIncrement = BidIncrementUtil.calculateIncrement(currentPrice);
                    double actualStep = Math.max(dynamicIncrement, selectedAuction.getMinStep());
                    nextBid = currentPrice + actualStep;
                }

                final double finalNextBid = nextBid;
                final String finalMaxAmountStr = maxAmountStr;
                PauseTransition delay = new PauseTransition(Duration.millis(UI_REFRESH_DELAY_MS));
                delay.setOnFinished(event -> {
                    // CHỐNG LỖI: showAndWait is not allowed during animation or layout processing
                    Platform.runLater(() -> showOutbidDialog(outbidAuctionId, finalNextBid,
                        finalMaxAmountStr));
                });
                delay.play();
            }
        });
    }

    private void showOutbidDialog(Long auctionId, double nextBid, String maxAmountStr) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Thông báo Auto-bid");
        dialog.setHeaderText("Kết thúc Auto-bid!");
        dialog.setContentText("Để tiếp tục Auto-bid, mức giá tối thiểu cần đặt là " + nextBid + " VND,\n"
                + "nhưng mức này đã vượt quá giới hạn tối đa bạn cài đặt (" + maxAmountStr + " VND).\n\n"
                + "Nếu muốn tiếp tục, vui lòng nhập giá tối đa mới:");


        dialog.showAndWait().ifPresentOrElse(newMaxStr -> {
            if (newMaxStr == null || newMaxStr.trim().isEmpty()) {
                showError("Giá nhập vào không hợp lệ, vui lòng thử lại.");
                // Hiển thị lại hộp thoại nếu nhập rỗng
                Platform.runLater(() -> showOutbidDialog(auctionId, nextBid, maxAmountStr));
                return;
            }
            try {
                double newMax = Double.parseDouble(newMaxStr.trim());
                if (newMax <= 0) {
                    showError("Giá nhập vào không hợp lệ, vui lòng thử lại.");
                    Platform.runLater(() -> showOutbidDialog(auctionId, nextBid, maxAmountStr));
                    return;
                }

                client.sendRequestWithTimeout(new SetAutoBidRequest(auctionId, newMax), res -> {
                    Platform.runLater(() -> {
                        if (res instanceof SuccessResponse) {
                            localAutoBids.put(auctionId, newMax);
                            syncAutoBidUI();
                        } else if (res instanceof ErrorResponse error) {
                            showError("Bật Auto-bid thất bại: " + error.message());
                            Platform.runLater(() -> showOutbidDialog(auctionId, nextBid, maxAmountStr));
                        }
                    });
                }, TIMEOUT_SECONDS);
            } catch (NumberFormatException e) {
                showError("Giá nhập vào không hợp lệ, vui lòng thử lại.");
                Platform.runLater(() -> showOutbidDialog(auctionId, nextBid, maxAmountStr));
            }
        }, () -> {
            // Trường hợp người dùng nhấn Cancel hoặc đóng dialog:
            // Đảm bảo xóa trạng thái local và reset UI về nút "Bật" (Yellow)
            localAutoBids.keySet().removeIf(id -> safeIdEquals(id, auctionId));
            syncAutoBidUI();
        });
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
    private void handleManageUsers() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/admin-user-management-dialog.fxml"));
            Parent root = loader.load();

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quản lý người dùng");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(menuAdminUsersTextLabel.getScene().getWindow());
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

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static class AuctionRow {
        private final SimpleStringProperty id;
        private final SimpleStringProperty name;
        private final SimpleStringProperty currentPrice;
        private final Tooltip currentPriceTooltip;
        private final SimpleStringProperty leader;
        private final SimpleStringProperty minStep;
        private final Tooltip minStepTooltip;
        private final SimpleStringProperty time;
        private final SimpleStringProperty status;
        private final Auction auction;

        public AuctionRow(String id, String name, double currentPriceAmount,
                          String leader, String minStep, String time, Auction auction) {
            this.id = new SimpleStringProperty(id);
            this.name = new SimpleStringProperty(name);
            this.currentPrice = new SimpleStringProperty(MoneyFormatter.formatCompactVnd(currentPriceAmount));
            this.currentPriceTooltip = createMoneyTooltip(MoneyFormatter.formatVnd(currentPriceAmount));
            this.leader = new SimpleStringProperty(leader);
            this.minStep = new SimpleStringProperty(minStep);
            this.minStepTooltip = "N/A".equals(minStep)
                    ? null
                    : createMoneyTooltip(MoneyFormatter.formatVnd(auction.getMinStep()));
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

        public Tooltip getCurrentPriceTooltip() {
            return currentPriceTooltip;
        }

        public Tooltip getMinStepTooltip() {
            return minStepTooltip;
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
