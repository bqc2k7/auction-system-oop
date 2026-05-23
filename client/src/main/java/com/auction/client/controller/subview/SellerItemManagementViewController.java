package com.auction.client.controller.subview;

import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.client.controller.dashboard.viewmodel.SellerItemsViewModel;
import com.auction.model.Item;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class SellerItemManagementViewController {
    @FXML private TableView<Item> itemTable;
    @FXML private TableColumn<Item, String> idColumn;
    @FXML private TableColumn<Item, String> nameColumn;
    @FXML private TableColumn<Item, String> descriptionColumn;
    @FXML private TableColumn<Item, String> statusColumn;
    @FXML private Button editItemButton;

    private DashboardCallbacks callbacks;
    private SellerItemsViewModel viewModel;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getId())));
        nameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        descriptionColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(cellData.getValue().getDescription())
        );
        statusColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(statusFor(cellData.getValue()))
        );
        itemTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldItem, newItem) -> updateEditButtonState()
        );
        updateEditButtonState();
    }

    public void onEnter(DashboardCallbacks callbacks, SellerItemsViewModel viewModel) {
        this.callbacks = callbacks;
        render(viewModel);
    }

    public void render(SellerItemsViewModel viewModel) {
        this.viewModel = viewModel;
        itemTable.setItems(FXCollections.observableArrayList(viewModel.ownedItems()));
        itemTable.refresh();
        updateEditButtonState();
    }

    @FXML
    private void handleCreateItem() {
        if (callbacks != null) {
            callbacks.onCreateItemRequested();
        }
    }

    @FXML
    private void handleEditItem() {
        Item selected = itemTable.getSelectionModel().getSelectedItem();
        if (callbacks != null && selected != null && !isAssigned(selected)) {
            callbacks.onEditItemRequested(selected.getId());
        }
    }

    private void updateEditButtonState() {
        if (editItemButton == null) {
            return;
        }
        Item selected = itemTable == null ? null : itemTable.getSelectionModel().getSelectedItem();
        editItemButton.setDisable(selected == null || isAssigned(selected));
    }

    private boolean isAssigned(Item item) {
        return item != null
                && item.getId() != null
                && viewModel != null
                && viewModel.assignedItemIds().contains(item.getId());
    }

    private String statusFor(Item item) {
        if (item == null || item.getId() == null || viewModel == null) {
            return "N/A";
        }
        return viewModel.assignedItemIds().contains(item.getId()) ? "Đã gán Auction" : "Chưa gán Auction";
    }
}
