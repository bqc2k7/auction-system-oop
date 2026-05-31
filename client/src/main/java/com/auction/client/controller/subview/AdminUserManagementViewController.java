package com.auction.client.controller.subview;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.client.ui.DialogStyleUtil;
import com.auction.network.dto.BanUserRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetUsersRequest;
import com.auction.network.dto.GetUsersResponse;
import com.auction.network.dto.SuccessResponse;
import com.auction.network.dto.UserSummary;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.util.List;

public class AdminUserManagementViewController {

    private static final int TIMEOUT_SECONDS = 10;
    private static final int STATUS_BADGE_SPACING = 6;
    private static final String[] STATUS_STYLE_CLASSES = {
            "status-running",
            "status-finished",
            "status-canceled",
            "status-open",
            "status-paid",
            "status-unknown"
    };

    @FXML private TextField searchField;
    @FXML private TableView<UserRow> userTable;
    @FXML private TableColumn<UserRow, String> idColumn;
    @FXML private TableColumn<UserRow, String> usernameColumn;
    @FXML private TableColumn<UserRow, String> emailColumn;
    @FXML private TableColumn<UserRow, String> roleColumn;
    @FXML private TableColumn<UserRow, String> statusColumn;
    @FXML private Button toggleBanButton;

    private DashboardCallbacks callbacks;
    private Client client;
    private List<UserSummary> allUsers = List.of();

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();

        idColumn.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        usernameColumn.setCellValueFactory(cellData -> cellData.getValue().usernameProperty());
        emailColumn.setCellValueFactory(cellData -> cellData.getValue().emailProperty());
        roleColumn.setCellValueFactory(cellData -> cellData.getValue().roleProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        statusColumn.setCellFactory(column -> createStatusCell());

        userTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> updateToggleButton(newVal)
        );
    }

    public void onEnter(DashboardCallbacks callbacks) {
        this.callbacks = callbacks;
        loadUsers();
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        applyFilter();
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        if (callbacks != null) {
            callbacks.onRefreshRequested();
        }
        loadUsers();
    }

    @FXML
    private void handleToggleBan(ActionEvent event) {
        UserRow selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Vui lòng chọn một người dùng!");
            return;
        }
        if ("ADMIN".equalsIgnoreCase(selected.getRole())) {
            showError("Không thể khóa tài khoản admin!");
            return;
        }
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }

        boolean newBanStatus = !selected.isBanned();
        String actionText = newBanStatus ? "khóa" : "mở khóa";

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        DialogStyleUtil.styleAlert(confirmAlert);
        confirmAlert.setTitle("Xác nhận cập nhật tài khoản");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText(
                "Bạn có chắc chắn muốn " + actionText + " tài khoản '"
                        + selected.usernameProperty().get() + "' không?"
        );
        confirmAlert.showAndWait().ifPresent(buttonType -> {
            if (buttonType != javafx.scene.control.ButtonType.OK) {
                return;
            }
            client.sendRequestWithTimeout(new BanUserRequest(selected.getId(), newBanStatus), response -> {
                Platform.runLater(() -> {
                    if (response instanceof SuccessResponse) {
                        showInfo("Thành công", "Đã cập nhật trạng thái tài khoản thành công!");
                        loadUsers();
                    } else if (response instanceof ErrorResponse error) {
                        showError("Lỗi: " + error.message());
                    } else {
                        showError("Phản hồi không hợp lệ!");
                    }
                });
            }, TIMEOUT_SECONDS);
        });
    }

    private void loadUsers() {
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }

        client.sendRequestWithTimeout(new GetUsersRequest(), response -> {
            Platform.runLater(() -> handleGetUsersResponse(response));
        }, TIMEOUT_SECONDS);
    }

    private void handleGetUsersResponse(Object response) {
        if (response instanceof GetUsersResponse getUsersResponse) {
            allUsers = List.copyOf(getUsersResponse.users());
            applyFilter();
        } else if (response instanceof ErrorResponse error) {
            showError("Lỗi tải người dùng: " + error.message());
        } else {
            showError("Phản hồi không hợp lệ!");
        }
    }

    private void applyFilter() {
        String query = searchField == null || searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase();

        List<UserSummary> filteredUsers = allUsers.stream()
                .filter(user -> matchesSearch(user, query))
                .toList();
        updateTable(filteredUsers);
    }

    private boolean matchesSearch(UserSummary user, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        return user.username().toLowerCase().contains(query)
                || user.email().toLowerCase().contains(query)
                || user.role().toLowerCase().contains(query)
                || String.valueOf(user.id()).contains(query);
    }

    private void updateTable(List<UserSummary> users) {
        ObservableList<UserRow> rows = FXCollections.observableArrayList();
        for (UserSummary user : users) {
            rows.add(new UserRow(user));
        }
        userTable.setItems(rows);
        userTable.getSelectionModel().clearSelection();
        updateToggleButton(null);
    }

    private void updateToggleButton(UserRow selected) {
        if (selected == null) {
            toggleBanButton.setDisable(true);
            toggleBanButton.setText("Khóa / Mở khóa");
            return;
        }
        if ("ADMIN".equalsIgnoreCase(selected.getRole())) {
            toggleBanButton.setDisable(true);
            toggleBanButton.setText("Khóa / Mở khóa");
            return;
        }
        toggleBanButton.setDisable(false);
        toggleBanButton.setText(selected.isBanned() ? "Mở khóa" : "Khóa tài khoản");
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        DialogStyleUtil.styleAlert(alert);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        DialogStyleUtil.styleAlert(alert);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private TableCell<UserRow, String> createStatusCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                getStyleClass().removeAll(STATUS_STYLE_CLASSES);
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
                badge.getStyleClass().add(statusStyleClass(status));
                setText(null);
                setGraphic(badge);
            }
        };
    }

    private String statusStyleClass(String status) {
        return switch (status) {
            case "Hoạt động" -> "status-running";
            case "Bị khóa" -> "status-canceled";
            default -> "status-unknown";
        };
    }

    public static class UserRow {
        private final SimpleStringProperty id;
        private final SimpleStringProperty username;
        private final SimpleStringProperty email;
        private final SimpleStringProperty role;
        private final SimpleStringProperty status;
        private final boolean banned;
        private final Long rawId;
        private final String rawRole;

        public UserRow(UserSummary user) {
            this.rawId = user.id();
            this.rawRole = user.role();
            this.banned = user.banned();
            this.id = new SimpleStringProperty(String.valueOf(user.id()));
            this.username = new SimpleStringProperty(user.username());
            this.email = new SimpleStringProperty(user.email());
            this.role = new SimpleStringProperty(user.role());
            this.status = new SimpleStringProperty(user.banned() ? "Bị khóa" : "Hoạt động");
        }

        public SimpleStringProperty idProperty() {
            return id;
        }

        public SimpleStringProperty usernameProperty() {
            return username;
        }

        public SimpleStringProperty emailProperty() {
            return email;
        }

        public SimpleStringProperty roleProperty() {
            return role;
        }

        public SimpleStringProperty statusProperty() {
            return status;
        }

        public Long getId() {
            return rawId;
        }

        public boolean isBanned() {
            return banned;
        }

        public String getRole() {
            return rawRole;
        }
    }
}
