package com.auction.client.controller.subview;

import com.auction.client.MainApp;
import com.auction.client.MoneyFormatter;
import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.client.controller.dashboard.viewmodel.SellerAuctionsViewModel;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.format.DateTimeFormatter;

public class SellerAuctionManagementViewController {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    @FXML private TableView<AuctionSummary> auctionTable;
    @FXML private TableColumn<AuctionSummary, String> idColumn;
    @FXML private TableColumn<AuctionSummary, String> itemColumn;
    @FXML private TableColumn<AuctionSummary, String> priceColumn;
    @FXML private TableColumn<AuctionSummary, String> timeColumn;
    @FXML private TableColumn<AuctionSummary, String> statusColumn;
    @FXML private Button editAuctionButton;

    private DashboardCallbacks callbacks;
    private SellerAuctionsViewModel viewModel;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(cellData -> new SimpleStringProperty(displayId(cellData.getValue())));
        itemColumn.setCellValueFactory(cellData -> new SimpleStringProperty(itemName(cellData.getValue())));
        priceColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                MoneyFormatter.formatVnd(cellData.getValue().currentAmount())));
        timeColumn.setCellValueFactory(cellData -> new SimpleStringProperty(timeText(cellData.getValue().auction())));
        statusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().auction().getStatus().toString()
        ));
        auctionTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSummary, newSummary) -> updateEditButtonState()
        );
        updateEditButtonState();
    }

    public void onEnter(DashboardCallbacks callbacks, SellerAuctionsViewModel viewModel) {
        this.callbacks = callbacks;
        render(viewModel);
    }

    public void render(SellerAuctionsViewModel viewModel) {
        this.viewModel = viewModel;
        auctionTable.setItems(FXCollections.observableArrayList(
                viewModel.auctionSummaries().stream()
                        .filter(summary -> summary.auction() != null
                                && summary.auction().getItemId() != null
                                && viewModel.sellerItemIds().contains(summary.auction().getItemId()))
                        .toList()
        ));
        auctionTable.refresh();
        updateEditButtonState();
    }

    @FXML
    private void handleCreateAuction() {
        if (callbacks != null) {
            callbacks.onCreateAuctionRequested();
        }
    }

    @FXML
    private void handleEditAuction() {
        AuctionSummary selected = auctionTable.getSelectionModel().getSelectedItem();
        if (callbacks != null && isOpen(selected)) {
            callbacks.onEditAuctionRequested(selected.auction().getId());
        }
    }

    private void updateEditButtonState() {
        if (editAuctionButton == null) {
            return;
        }
        AuctionSummary selected = auctionTable == null ? null : auctionTable.getSelectionModel().getSelectedItem();
        editAuctionButton.setDisable(!isOpen(selected));
    }

    private boolean isOpen(AuctionSummary summary) {
        if (summary == null || summary.auction() == null) {
            return false;
        }
        summary.auction().refreshStatus();
        return summary.auction().getStatus() == AuctionStatus.OPEN;
    }

    private String displayId(AuctionSummary summary) {
        if (summary == null || summary.auction() == null || summary.auction().getId() == null || viewModel == null) {
            return "N/A";
        }
        return viewModel.auctionDisplayIds().getOrDefault(
                summary.auction().getId(),
                String.valueOf(summary.auction().getId())
        );
    }

    private String itemName(AuctionSummary summary) {
        if (summary == null || summary.auction() == null) {
            return "N/A";
        }
        Item item = MainApp.getCachedItem(summary.auction().getItemId());
        return item == null ? "Item #" + summary.auction().getItemId() : item.getName();
    }

    private String timeText(Auction auction) {
        return auction == null || auction.getEndTime() == null
                ? "N/A"
                : auction.getEndTime().format(TIME_FORMATTER);
    }
}
