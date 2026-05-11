package com.auction.client.controller;

import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.Request;
import com.auction.network.RequestType;
import com.auction.network.dto.PlaceBidRequest;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardController {

    public static final int TIMEOUT_SECONDS = 10;
    // Header Controls
    @FXML
    private Label userInfoLabel;
    @FXML
    private Label userRoleLabel;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> statusFilterComboBox;

    // Table Controls
    @FXML
    private TableView<AuctionRow> auctionTable;
    @FXML
    private TableColumn<AuctionRow, String> idColumn;
    @FXML
    private TableColumn<AuctionRow, String> nameColumn;
    @FXML
    private TableColumn<AuctionRow, String> currentPriceColumn;
    @FXML
    private TableColumn<AuctionRow, String> minStepColumn;
    @FXML
    private TableColumn<AuctionRow, String> timeColumn;
    @FXML
    private TableColumn<AuctionRow, String> statusColumn;
    @FXML
    private TableColumn<AuctionRow, String> actionColumn;

    // Right Panel - Thông tin chung
    @FXML
    private Label detailProductName;
    @FXML
    private Label detailDescription;
    @FXML
    private Label startPriceLabel;
    @FXML
    private Label totalBidsLabel;

    // Right Panel - Phân quyền (Role Panels)
    @FXML
    private VBox bidderPanel;
    @FXML
    private VBox sellerPanel;
    @FXML
    private VBox adminPanel;

    // Các Control trong Bidder Panel
    @FXML
    private ListView<String> bidHistoryListView;
    @FXML
    private TextField bidAmountField;

    // Lưu thông tin user hiện tại
    private String currentUsername;
    private String currentRole;
    private Client client;
    private List<Auction> allAuctions;
    private Auction selectedAuction;
    private Map<Long, Item> itemCache; // Cache item để tránh gửi request liên tục

    @FXML
    public void initialize() {
        this.itemCache = new HashMap<>();

        if (statusFilterComboBox != null) {
            statusFilterComboBox.getItems().addAll("Tất cả", "Đang diễn ra", "Chờ bắt đầu", "Đã kết thúc");
        }

        // Setup table columns binding
        if (idColumn != null) {
            idColumn.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        }
        if (nameColumn != null) {
            nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        }
        if (currentPriceColumn != null) {
            currentPriceColumn.setCellValueFactory(cellData -> cellData.getValue().currentPriceProperty());
        }
        if (minStepColumn != null) {
            minStepColumn.setCellValueFactory(cellData -> cellData.getValue().minStepProperty());
        }
        if (timeColumn != null) {
            timeColumn.setCellValueFactory(cellData -> cellData.getValue().timeProperty());
        }
        if (statusColumn != null) {
            statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        }

        // Setup TableView selection listener để cập nhật right panel
        if (auctionTable != null) {
            auctionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) {
                    updateDetailPanel(newVal);
                }
            });
        }

        // Mặc định ẩn tất cả các panel khi mới load FXML
        hideAllPanels();

        // Lấy Client global từ MainApp
        this.client = MainApp.getGlobalClient();
    }

    /**
     * Hàm này cực kỳ quan trọng. Bạn sẽ gọi nó từ LoginController sau khi đăng nhập thành công
     * Ví dụ: dashboardController.setupUserContext("Nguyễn Văn A", "SELLER");
     */
    public void setupUserContext(String username, String role) {
        this.currentUsername = username;
        this.currentRole = role;

        userInfoLabel.setText("Xin chào, " + username + "!");
        userRoleLabel.setText("Vai trò: " + role);

        hideAllPanels();

        // Bật Panel tương ứng với Role
        if (role.equalsIgnoreCase("BIDDER")) {
            bidderPanel.setVisible(true);
            bidderPanel.setManaged(true);
        } else if (role.equalsIgnoreCase("SELLER")) {
            sellerPanel.setVisible(true);
            sellerPanel.setManaged(true);
        } else if (role.equalsIgnoreCase("ADMIN")) {
            adminPanel.setVisible(true);
            adminPanel.setManaged(true);
        }

        // Load danh sách auction từ Server
        loadAuctionList();
    }

    private void hideAllPanels() {
        // setManaged(false) giúp JavaFX thu hồi không gian của component đó, tránh để lại khoảng trống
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

    /**
     * Load danh sách phiên đấu giá từ Server
     */
    private void loadAuctionList() {
        if (client == null || !client.isConnected()) {
            System.err.println("Lỗi: Client không khả dụng!");
            return;
        }

        client.sendRequestWithTimeout(
                new Request(RequestType.GET_AUCTIONS, null),
                response -> {
                    Platform.runLater(() -> {
                        if (response.isSuccess()) {
                            allAuctions = (List<Auction>) response.getData();
                            updateTableView(allAuctions);
                            loadItems(); // Load items để populate cache và update table
                        } else {
                            System.err.println("Lỗi tải danh sách phiên đấu giá: " + response.getMessage());
                        }
                    });
                },
                TIMEOUT_SECONDS
        );
    }

    /**
     * Load danh sách items từ server để populate cache
     */
    private void loadItems() {
        if (client == null || !client.isConnected()) {
            return;
        }

        client.sendRequestWithTimeout(
            new Request(RequestType.GET_ITEMS, null),
            response -> {
                Platform.runLater(() -> {
                    if (response.isSuccess()) {
                        List<Item> items = (List<Item>) response.getData();
                        if (items != null) {
                            for (Item item : items) {
                                itemCache.put(item.getId(), item);
                            }
                        }
                        // Update table sau khi load items
                        updateTableView(allAuctions);
                    } else {
                        System.err.println("Lỗi tải danh sách items: " + response.getMessage());
                    }
                });
            },
            TIMEOUT_SECONDS
        );
    }

    /**
     * Cập nhật TableView với danh sách phiên đấu giá
     */
    private void updateTableView(List<Auction> auctions) {
        if (auctionTable == null || auctions == null) {
            return;
        }

        ObservableList<AuctionRow> rows = FXCollections.observableArrayList();

        for (Auction auction : auctions) {
            // Lấy thông tin Item từ cache hoặc gửi request
            Item item = itemCache.get(auction.getItemId());
            if (item == null) {
                // Nếu chưa có trong cache, gửi request GET_ITEM
                // Tạm thời để trống, Server sẽ implement sau
                item = null;
            }

            String itemName = (item != null) ? item.getName() : "Loading...";
            double highestBid = 0.0;
            if (auction.getBids() != null && !auction.getBids().isEmpty()) {
                highestBid = auction.getBids().stream().mapToDouble(Bid::getAmount).max().orElse(0.0);
            } else if (item != null) {
                highestBid = item.getStartingPrice();
            }

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd/MM");
            String timeStr = auction.getEndTime() != null
                    ? auction.getEndTime().format(formatter)
                    : "N/A";

            String auctionIdStr = auction.getId() != null ? auction.getId().toString() : "N/A";

            AuctionRow row = new AuctionRow(
                    auctionIdStr,
                    itemName,
                    String.format("%.0f", highestBid),
                    "10", // minStep hardcode
                    timeStr,
                    auction.getStatus().toString(),
                    auction
            );
            rows.add(row);
        }

        auctionTable.setItems(rows);
    }

    /**
     * Cập nhật thông tin chi tiết khi chọn row trong TableView
     */
    private void updateDetailPanel(AuctionRow row) {
        this.selectedAuction = row.getAuction();

        if (selectedAuction == null) {
            return;
        }

        // Update thông tin item
        Item item = itemCache.get(selectedAuction.getItemId());
        if (item != null) {
            detailProductName.setText(item.getName());
            detailDescription.setText(item.getDescription());
            startPriceLabel.setText(String.format("%.0f VNĐ", item.getStartingPrice()));
        } else {
            detailProductName.setText("Loading...");
            detailDescription.setText("Loading...");
            startPriceLabel.setText("Loading...");
        }

        // Update số bids
        double currentPrice = 0.0;
        if (selectedAuction.getBids() != null && !selectedAuction.getBids().isEmpty()) {
            currentPrice = selectedAuction.getBids().stream().mapToDouble(Bid::getAmount).max().orElse(0.0);
        } else {
            // Nếu không có bid nào, lấy giá khởi điểm của item
            Item associatedItem = itemCache.get(selectedAuction.getItemId());
            if (associatedItem != null) {
                currentPrice = associatedItem.getStartingPrice();
            }
        }
        totalBidsLabel.setText(String.format("%.0f VNĐ", currentPrice));

        // Update bid history
        if (bidHistoryListView != null) {
            bidHistoryListView.getItems().clear();
            if (selectedAuction.getBids() != null) {
                for (Bid bid : selectedAuction.getBids()) {
                    bidHistoryListView.getItems().add("User " + bid.getBidderId() + " - " + bid.getAmount() + "đ");
                }
            }
        }
    }

    /**
     * Load chi tiết phiên đấu giá từ Server
     */
    private void loadAuctionDetail(Auction auction) {
        if (client == null || !client.isConnected()) {
            return;
        }

        // Gửi request GET_AUCTION để lấy chi tiết
//    client.sendRequestWithTimeout(
//      new Request(RequestType.GET_AUCTION, auction.getId()),
//      response -> {
//        Platform.runLater(() -> {
//          if (response.isSuccess()) {
//            Auction detailedAuction = (Auction) response.getData();
//            this.selectedAuction = detailedAuction;
//
//            // Update UI
//            if (detailedAuction.getBids() != null && !detailedAuction.getBids().isEmpty()) {
//              double currentPrice = detailedAuction.getBids().get(detailedAuction.getBids().size() - 1).getAmount();
//              totalBidsLabel.setText(String.format("%.0f VNĐ", currentPrice));
//            }
//
//            // Load bid history
//            if (bidHistoryListView != null && detailedAuction.getBids() != null) {
//              bidHistoryListView.getItems().clear();
//              for (var bid : detailedAuction.getBids()) {
//                bidHistoryListView.getItems().add("User " + bid.getBidderId() + " - " + bid.getAmount() + "đ");
//              }
//            }
//          }
//        });
//      },
//      TIMEOUT_SECONDS
//    );
    }

    // ---- CÁC HÀM XỬ LÝ SỰ KIỆN NÚT BẤM ----

    @FXML
    private void handleLogout(ActionEvent event) {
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
        System.out.println("Chuẩn bị mở dialog: Tạo sản phẩm mới");
        try {
            FXMLLoader loader = new FXMLLoader(getClass()
                    .getResource("/com/auction/client/view/create-item-dialog.fxml"));
            Parent root = loader.load();

            CreateItemDialogController controller = loader.getController();
            // Callback khi tạo thành công - reload danh sách auction
            controller.setOnSuccessCallback(() -> {
                System.out.println("Sản phẩm tạo thành công, reloading...");
                loadAuctionList();
            });

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Tạo Sản Phẩm Mới");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();

        } catch (IOException e) {
            System.err.println("Lỗi tải dialog tạo sản phẩm!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCreateAuction(ActionEvent event) {
        System.out.println("Chuẩn bị mở dialog: Tạo phiên đấu giá");
        try {
            FXMLLoader loader = new FXMLLoader(getClass()
                    .getResource("/com/auction/client/view/create-auction-dialog.fxml"));
            Parent root = loader.load();

            CreateAuctionDialogController controller = loader.getController();
            controller.setCurrentUsername(currentUsername);
            // Callback khi tạo thành công - reload danh sách auction
            controller.setOnSuccessCallback(() -> {
                System.out.println("Phiên đấu giá tạo thành công, reloading...");
                loadAuctionList();
            });

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Tạo Phiên Đấu Giá");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(((Node) event.getSource()).getScene().getWindow());
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();

        } catch (IOException e) {
            System.err.println("Lỗi tải dialog tạo phiên đấu giá!");
            e.printStackTrace();
        }
    }

    @FXML
    private void handlePlaceBid(ActionEvent event) {
        String bidAmount = bidAmountField.getText().trim();

        if (bidAmount.isEmpty()) {
            System.out.println("Vui lòng nhập số tiền!");
            return;
        }

        if (selectedAuction == null) {
            System.out.println("Vui lòng chọn phiên đấu giá!");
            return;
        }

        if (client == null) {
            System.err.println("Lỗi: Client không khả dụng!");
            return;
        }

        try {
            double amount = Double.parseDouble(bidAmount);

            // Validate bid amount
            Item item = itemCache.get(selectedAuction.getItemId());
            if (item == null) {
                System.err.println("Không tìm thấy item cho auction này!");
                return;
            }
            double minBid = item.getStartingPrice();
            if (selectedAuction.getBids() != null && !selectedAuction.getBids().isEmpty()) {
                minBid = selectedAuction.getBids().stream().mapToDouble(Bid::getAmount).max().orElse(minBid);
            }
            if (amount <= minBid) {
                System.err.println("Giá đặt phải lớn hơn giá hiện tại: " + minBid);
                return;
            }

            System.out.println(
                    "Chuẩn bị gửi Request: PLACE_BID với giá: " + amount + " cho phiên " + selectedAuction.getId());

            // Server expect: Object[] {auctionId, userId, price}
            // Tạm dùng username hash làm userId (cần lấy từ login response)
            long userId = currentUsername.hashCode() & Long.MAX_VALUE; // Convert to positive long
            // Tạo PlaceBidRequest DTO
            PlaceBidRequest placeBidRequest = new PlaceBidRequest(selectedAuction.getId(), userId, amount);

            client.sendRequestWithTimeout(
                    new Request(RequestType.PLACE_BID, placeBidRequest),
                    response -> {
                        Platform.runLater(() -> {
                            if (response.isSuccess()) {
                                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                                alert.setTitle("Thành công");
                                alert.setHeaderText(null);
                                alert.setContentText("Đặt giá thành công!");
                                alert.showAndWait();
                                bidAmountField.clear();
                                // Reload danh sách để cập nhật giá hiện tại
                                loadAuctionList();
                            } else {
                                Alert alert = new Alert(Alert.AlertType.ERROR);
                                alert.setTitle("Lỗi");
                                alert.setHeaderText(null);
                                alert.setContentText("Đặt giá thất bại: " + response.getMessage());
                                alert.showAndWait();
                            }
                        });
                    },
                    TIMEOUT_SECONDS
            );

        } catch (NumberFormatException e) {
            System.err.println("Giá không hợp lệ!");
        }
    }

    @FXML
    private void handleDeleteAuction(ActionEvent event) {
        if (selectedAuction == null) {
            System.out.println("Vui lòng chọn phiên đấu giá để xóa!");
            return;
        }

        System.out.println("Admin thực hiện: Xóa phiên đấu giá " + selectedAuction.getId());

        if (client == null) {
            System.err.println("Lỗi: Client không khả dụng!");
            return;
        }

//    Map<String, Object> deleteData = new HashMap<>();
//    deleteData.put("auctionId", selectedAuction.getId());
//
//    client.sendRequestWithTimeout(
//      new Request(RequestType.DELETE_AUCTION, deleteData),
//      response -> {
//        Platform.runLater(() -> {
//          if (response.isSuccess()) {
//            System.out.println("✓ Xóa phiên đấu giá thành công!");
//            loadAuctionList();
//          } else {
//            System.err.println("✗ Lỗi: " + response.getMessage());
//          }
//        });
//      },
//      TIMEOUT_SECONDS
//    );
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        String searchQuery = searchField.getText().trim();
        if (searchQuery.isEmpty()) {
            System.out.println("Tìm kiếm trống, hiển thị tất cả phiên đấu giá");
            updateTableView(allAuctions);
            return;
        }

        if (client == null) {
            System.err.println("Lỗi: Client không khả dụng!");
            return;
        }

        System.out.println("Tìm kiếm sản phẩm: " + searchQuery);

        // Gửi Request GET_AUCTIONS đến Server với keyword tìm kiếm
        client.sendRequestWithTimeout(
                new Request(RequestType.GET_AUCTIONS, searchQuery),
                response -> {
                    Platform.runLater(() -> {
                        if (response.isSuccess()) {
                            List<Auction> searchResults = (List<Auction>) response.getData();
                            System.out.println(
                                    "Tìm thấy " + (searchResults != null ? searchResults.size() : 0) + " kết quả");
                            updateTableView(searchResults);
                        } else {
                            System.err.println("✗ Lỗi tìm kiếm: " + response.getMessage());
                        }
                    });
                },
                TIMEOUT_SECONDS
        );
    }

    /**
     * Inner class đại diện cho một dòng trong TableView
     */
    public static class AuctionRow {
        private final SimpleStringProperty id;
        private final SimpleStringProperty name;
        private final SimpleStringProperty currentPrice;
        private final SimpleStringProperty minStep;
        private final SimpleStringProperty time;
        private final SimpleStringProperty status;
        private final Auction auction;

        public AuctionRow(String id, String name, String currentPrice, String minStep,
                          String time, String status, Auction auction) {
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
