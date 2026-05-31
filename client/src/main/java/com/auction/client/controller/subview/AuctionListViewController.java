package com.auction.client.controller.subview;

import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.client.controller.dashboard.RoleCapabilities;
import com.auction.client.controller.dashboard.UserContext;
import com.auction.client.controller.dashboard.viewmodel.AuctionListViewModel;
import com.auction.client.controller.dashboard.viewmodel.AuctionRowViewModel;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import java.util.function.Function;

public class AuctionListViewController {
    private static final int MONEY_TOOLTIP_DELAY_MS = 1000;
    private static final int STATUS_BADGE_SPACING = 6;

    @FXML private Label titleLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterComboBox;
    @FXML private Button deleteAuctionButton;
    @FXML private TableView<AuctionRowViewModel> auctionTable;
    @FXML private TableColumn<AuctionRowViewModel, String> idColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> nameColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> currentPriceColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> leaderColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> minStepColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> timeColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> statusColumn;

    private DashboardCallbacks callbacks;

    @FXML
    public void initialize() {
        statusFilterComboBox.getItems().setAll("ALL", "OPEN", "RUNNING", "FINISHED", "CANCELED", "PAID");
        statusFilterComboBox.setValue("ALL");
        statusFilterComboBox.setOnAction(event -> emitSearch());

        idColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().displayId()));
        nameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().productName()));
        currentPriceColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().currentPrice()));
        currentPriceColumn.setCellFactory(column -> createTooltipCell(AuctionRowViewModel::currentPriceTooltip));
        leaderColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().leader()));
        minStepColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().minStep()));
        minStepColumn.setCellFactory(column -> createTooltipCell(AuctionRowViewModel::minStepTooltip));
        timeColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().time()));
        statusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().status()));
        statusColumn.setCellFactory(column -> createStatusCell());

        auctionTable.setRowFactory(tableView -> {
            TableRow<AuctionRowViewModel> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY
                        && event.getClickCount() == 1
                        && callbacks != null
                        && !row.isEmpty()) {
                    callbacks.onAuctionRowClicked(row.getItem().auctionId());
                }
            });
            return row;
        });
    }

    public void onEnter(UserContext userContext, RoleCapabilities capabilities, AuctionListViewModel viewModel) {
        titleLabel.setText("Danh sách phiên đấu giá");
        deleteAuctionButton.setVisible(capabilities.canDeleteAuction());
        deleteAuctionButton.setManaged(capabilities.canDeleteAuction());
        render(viewModel);
    }

    public void bindCallbacks(DashboardCallbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void onExit() {
        callbacks = null;
    }

    public void render(AuctionListViewModel viewModel) {
        searchField.setText(viewModel.searchQuery() == null ? "" : viewModel.searchQuery());
        statusFilterComboBox.setValue(viewModel.statusFilter() == null ? "ALL" : viewModel.statusFilter());
        deleteAuctionButton.setVisible(viewModel.showDeleteAction());
        deleteAuctionButton.setManaged(viewModel.showDeleteAction());
        auctionTable.setItems(FXCollections.observableArrayList(viewModel.rows()));
        auctionTable.getSelectionModel().clearSelection();
        if (viewModel.selectedAuctionId() != null) {
            auctionTable.getItems().stream()
                    .filter(row -> viewModel.selectedAuctionId().equals(row.auctionId()))
                    .findFirst()
                    .ifPresent(row -> auctionTable.getSelectionModel().select(row));
        }
    }

    @FXML
    private void handleSearch() {
        emitSearch();
    }

    @FXML
    private void handleRefresh() {
        if (callbacks != null) {
            callbacks.onRefreshRequested();
        }
    }

    @FXML
    private void handleDeleteAuction() {
        if (callbacks == null || auctionTable.getSelectionModel().getSelectedItem() == null) {
            return;
        }
        callbacks.onDeleteAuctionRequested(auctionTable.getSelectionModel().getSelectedItem().auctionId());
    }

    private void emitSearch() {
        if (callbacks != null) {
            callbacks.onSearchChanged(searchField.getText(), statusFilterComboBox.getValue());
        }
    }

    private TableCell<AuctionRowViewModel, String> createTooltipCell(
            Function<AuctionRowViewModel, String> tooltipGetter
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
                setText(item);
                String tooltipText = tooltipGetter.apply(getTableRow().getItem());
                setTooltip(tooltipText == null || tooltipText.isBlank() ? null : createMoneyTooltip(tooltipText));
            }
        };
    }

    private TableCell<AuctionRowViewModel, String> createStatusCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeAll(
                        "status-running",
                        "status-finished",
                        "status-canceled",
                        "status-open",
                        "status-paid"
                );
                if (empty || status == null) {
                    setText(null);
                    setGraphic(null);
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
                setText(null);
                setGraphic(badge);
            }
        };
    }

    private static Tooltip createMoneyTooltip(String text) {
        Tooltip tooltip = new Tooltip(text);
        tooltip.setShowDelay(Duration.millis(MONEY_TOOLTIP_DELAY_MS));
        return tooltip;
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
}
