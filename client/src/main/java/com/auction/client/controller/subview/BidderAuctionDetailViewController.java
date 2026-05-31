package com.auction.client.controller.subview;

import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.client.controller.dashboard.viewmodel.BidHistoryRowViewModel;
import com.auction.client.controller.dashboard.viewmodel.BidderAuctionDetailViewModel;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

public class BidderAuctionDetailViewController {
    private static final int MONEY_TOOLTIP_DELAY_MS = 1000;
    private static final double BID_HISTORY_DOT_RADIUS = 4.0;
    private static final double BID_HISTORY_LEFT_GROUP_SPACING = 8.0;
    private static final double BID_HISTORY_RIGHT_GROUP_SPACING = 6.0;
    private static final double BID_HISTORY_ROW_SPACING = 10.0;
    private static final double STATUS_BADGE_SPACING = 6.0;

    @FXML private Label titleLabel;
    @FXML private HBox statusBadgeContainer;
    @FXML private Label currentPriceCaptionLabel;
    @FXML private Label currentPriceLabel;
    @FXML private Label minStepLabel;
    @FXML private Label categoryLabel;
    @FXML private Label startingPriceLabel;
    @FXML private Label productDescriptionLabel;
    @FXML private LineChart<Number, Number> priceBidLineChart;
    @FXML private VBox bidHistoryContainer;
    @FXML private TextField bidAmountField;
    @FXML private TextField maxPriceField;
    @FXML private Button autoBidToggleButton;
    @FXML private VBox bidPanel;

    private DashboardCallbacks callbacks;
    private BidderAuctionDetailViewModel viewModel;
    private boolean canPlaceBid;

    public void onEnter(DashboardCallbacks callbacks, BidderAuctionDetailViewModel viewModel, boolean canPlaceBid) {
        this.callbacks = callbacks;
        this.canPlaceBid = canPlaceBid;
        if (bidPanel != null) {
            bidPanel.setVisible(canPlaceBid);
            bidPanel.setManaged(canPlaceBid);
        }
        render(viewModel);
    }

    public void onExit() {
        callbacks = null;
    }

    public void render(BidderAuctionDetailViewModel viewModel) {
        this.viewModel = viewModel;
        titleLabel.setText(viewModel.displayId() + " - " + viewModel.productName());
        renderStatusBadge(viewModel.status());
        currentPriceCaptionLabel.setText(viewModel.currentPriceCaption());
        currentPriceLabel.setText(viewModel.currentPrice());
        currentPriceLabel.setTooltip(createMoneyTooltip(viewModel.currentPriceTooltip()));
        minStepLabel.setText("Bước nhảy tối thiểu: " + viewModel.minStep());
        minStepLabel.setTooltip(createMoneyTooltip(viewModel.minStepTooltip()));
        categoryLabel.setText(viewModel.category());
        startingPriceLabel.setText(viewModel.startingPrice());
        startingPriceLabel.setTooltip(createMoneyTooltip(viewModel.startingPriceTooltip()));
        productDescriptionLabel.setText(viewModel.description());
        renderChart(viewModel);
        renderBidHistory(viewModel);
        if (canPlaceBid) {
            renderAutoBid(viewModel);
        }
    }

    private void renderStatusBadge(String status) {
        statusBadgeContainer.getChildren().clear();
        if (status == null || status.isBlank()) {
            return;
        }
        Label dot = new Label("●");
        dot.getStyleClass().add("status-dot");
        Label text = new Label(status);
        text.getStyleClass().add("status-text");
        HBox badge = new HBox(STATUS_BADGE_SPACING, dot, text);
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.setMaxWidth(HBox.USE_PREF_SIZE);
        badge.getStyleClass().add("status-badge");
        String statusStyleClass = statusStyleClass(status);
        if (statusStyleClass != null) {
            badge.getStyleClass().add(statusStyleClass);
        }
        statusBadgeContainer.getChildren().add(badge);
    }

    private String statusStyleClass(String status) {
        return switch (status == null ? "" : status.toUpperCase()) {
            case "RUNNING" -> "status-running";
            case "FINISHED" -> "status-finished";
            case "CANCELED" -> "status-canceled";
            case "OPEN" -> "status-open";
            case "PAID" -> "status-paid";
            default -> null;
        };
    }

    @FXML
    private void handleBack() {
        if (callbacks != null) {
            callbacks.onBackRequested();
        }
    }

    @FXML
    private void handlePlaceBid() {
        if (callbacks == null || viewModel == null) {
            return;
        }
        try {
            double amount = Double.parseDouble(bidAmountField.getText().trim());
            callbacks.onPlaceBidRequested(viewModel.auctionId(), amount);
        } catch (NumberFormatException e) {
            bidAmountField.requestFocus();
        }
    }

    @FXML
    private void handleToggleAutoBid() {
        if (callbacks == null || viewModel == null) {
            return;
        }
        if (viewModel.autoBidEnabled()) {
            callbacks.onToggleAutoBidRequested(viewModel.auctionId(), null);
            return;
        }
        try {
            double maxAmount = Double.parseDouble(maxPriceField.getText().trim());
            callbacks.onToggleAutoBidRequested(viewModel.auctionId(), maxAmount);
        } catch (NumberFormatException e) {
            maxPriceField.requestFocus();
        }
    }

    private void renderChart(BidderAuctionDetailViewModel viewModel) {
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        for (BidderAuctionDetailViewModel.ChartPoint point : viewModel.chartPoints()) {
            series.getData().add(new XYChart.Data<>(point.index(), point.amount()));
        }
        priceBidLineChart.getData().setAll(series);
        Platform.runLater(() -> {
            for (int i = 0; i < series.getData().size(); i++) {
                Node node = series.getData().get(i).getNode();
                if (node != null) {
                    Tooltip.install(node, createMoneyTooltip(viewModel.chartPoints().get(i).tooltip()));
                }
            }
        });
    }

    private void renderBidHistory(BidderAuctionDetailViewModel viewModel) {
        bidHistoryContainer.getChildren().clear();
        if (viewModel.bidHistoryRows().isEmpty()) {
            bidHistoryContainer.setAlignment(Pos.CENTER);
            Label empty = new Label("Chưa có lượt đặt giá nào");
            empty.getStyleClass().add("bid-history-empty");
            bidHistoryContainer.getChildren().add(empty);
            return;
        }
        bidHistoryContainer.setAlignment(Pos.TOP_LEFT);
        for (BidHistoryRowViewModel row : viewModel.bidHistoryRows()) {
            bidHistoryContainer.getChildren().add(createBidHistoryRow(row));
        }
    }

    private HBox createBidHistoryRow(BidHistoryRowViewModel rowModel) {
        Circle dot = new Circle(BID_HISTORY_DOT_RADIUS);
        dot.getStyleClass().add("bid-row-dot");
        Label bidderName = new Label(rowModel.bidderName());
        bidderName.getStyleClass().add("bidder-name");
        HBox leftGroup = new HBox(BID_HISTORY_LEFT_GROUP_SPACING, dot, bidderName);
        leftGroup.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label amountLabel = new Label(rowModel.amount());
        amountLabel.getStyleClass().add("bid-amount");
        amountLabel.setTooltip(createMoneyTooltip(rowModel.amountTooltip()));

        HBox rightGroup = new HBox(BID_HISTORY_RIGHT_GROUP_SPACING, amountLabel);
        rightGroup.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(BID_HISTORY_ROW_SPACING, leftGroup, spacer, rightGroup);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("bid-row");
        row.getStyleClass().add(rowModel.topBid() ? "top-bid-row" : "normal-bid-row");
        row.getStyleClass().add("bid-row-divider");
        return row;
    }

    private void renderAutoBid(BidderAuctionDetailViewModel viewModel) {
        autoBidToggleButton.getStyleClass().removeAll("button-primary", "button-secondary", "button-danger");
        if (viewModel.autoBidEnabled()) {
            autoBidToggleButton.setText("Tắt Auto-bid");
            autoBidToggleButton.getStyleClass().add("button-danger");
            maxPriceField.setText(viewModel.autoBidMaxAmount());
            maxPriceField.setDisable(true);
        } else {
            autoBidToggleButton.setText("Bật Auto-bid");
            autoBidToggleButton.getStyleClass().add("button-secondary");
            maxPriceField.setDisable(false);
        }
    }

    private static Tooltip createMoneyTooltip(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Tooltip tooltip = new Tooltip(text);
        tooltip.setShowDelay(Duration.millis(MONEY_TOOLTIP_DELAY_MS));
        return tooltip;
    }
}
