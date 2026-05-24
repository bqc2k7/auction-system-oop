package com.auction.client.controller.subview;

import com.auction.client.controller.dashboard.viewmodel.AuctionRowViewModel;
import com.auction.client.controller.dashboard.viewmodel.BidderHistoryViewModel;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

public class BidderHistoryViewController {
    private static final int STATUS_BADGE_SPACING = 6;

    @FXML private TableView<AuctionRowViewModel> historyTable;
    @FXML private TableColumn<AuctionRowViewModel, String> idColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> nameColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> priceColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> leaderColumn;
    @FXML private TableColumn<AuctionRowViewModel, String> statusColumn;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().displayId()));
        nameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().productName()));
        priceColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().currentPrice()));
        leaderColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().leader()));
        statusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().status()));
        statusColumn.setCellFactory(column -> createStatusCell());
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

    public void onEnter(BidderHistoryViewModel viewModel) {
        render(viewModel);
    }

    public void render(BidderHistoryViewModel viewModel) {
        historyTable.setItems(FXCollections.observableArrayList(viewModel.rows()));
    }
}
