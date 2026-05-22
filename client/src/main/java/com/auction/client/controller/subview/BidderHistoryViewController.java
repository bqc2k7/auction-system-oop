package com.auction.client.controller.subview;

import com.auction.client.controller.dashboard.viewmodel.AuctionRowViewModel;
import com.auction.client.controller.dashboard.viewmodel.BidderHistoryViewModel;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class BidderHistoryViewController {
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
    }

    public void onEnter(BidderHistoryViewModel viewModel) {
        render(viewModel);
    }

    public void render(BidderHistoryViewModel viewModel) {
        historyTable.setItems(FXCollections.observableArrayList(viewModel.rows()));
    }
}
