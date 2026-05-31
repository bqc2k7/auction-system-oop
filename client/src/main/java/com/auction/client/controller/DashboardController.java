package com.auction.client.controller;

import com.auction.client.AuctionDisplayIds;
import com.auction.client.Client;
import com.auction.client.MainApp;
import com.auction.client.MoneyFormatter;
import com.auction.client.SceneNavigator;
import com.auction.client.controller.dashboard.ContentState;
import com.auction.client.controller.dashboard.DashboardCallbacks;
import com.auction.client.controller.dashboard.DashboardTab;
import com.auction.client.controller.dashboard.RoleCapabilities;
import com.auction.client.controller.dashboard.UserContext;
import com.auction.client.controller.dashboard.viewmodel.AuctionListViewModel;
import com.auction.client.controller.dashboard.viewmodel.AuctionRowViewModel;
import com.auction.client.controller.dashboard.viewmodel.BidHistoryRowViewModel;
import com.auction.client.controller.dashboard.viewmodel.BidderAuctionDetailViewModel;
import com.auction.client.controller.dashboard.viewmodel.BidderHistoryViewModel;
import com.auction.client.controller.dashboard.viewmodel.SellerAuctionsViewModel;
import com.auction.client.controller.dashboard.viewmodel.SellerItemsViewModel;
import com.auction.client.controller.subview.AdminUserManagementViewController;
import com.auction.client.controller.subview.AuctionListViewController;
import com.auction.client.controller.subview.BidderAuctionDetailViewController;
import com.auction.client.controller.subview.BidderHistoryViewController;
import com.auction.client.controller.subview.SellerAuctionManagementViewController;
import com.auction.client.controller.subview.SellerItemManagementViewController;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.AutoBidOutbidResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.CancelAuctionRequest;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.GetAuctionsRequest;
import com.auction.network.dto.GetAuctionsResponse;
import com.auction.network.dto.GetItemsRequest;
import com.auction.network.dto.GetItemsResponse;
import com.auction.network.dto.NotificationResponse;
import com.auction.client.ui.DialogStyleUtil;
import com.auction.util.AppConstant;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardController {

    private static final int TIMEOUT_SECONDS = 10;
    private static final int OUTBID_DIALOG_DELAY_MS = 300;

    @FXML private Label userInfoLabel;
    @FXML private Label userRoleLabel;
    @FXML private HBox menuDashboardLabel;
    @FXML private HBox menuSellerItemsLabel;
    @FXML private HBox menuSellerAuctionsLabel;
    @FXML private HBox menuAdminUsersLabel;
    @FXML private HBox menuBidderHistoryLabel;
    @FXML private StackPane contentHost;

    private String currentUsername;
    private String currentRole;
    private Client client;
    private Auction selectedAuction;
    private final Map<Long, Double> localAutoBids = new HashMap<>();
    private Long selectedAuctionId;
    private Long watchedAuctionId;
    private final Map<Long, String> auctionDisplayIds = new HashMap<>();
    private List<AuctionSummary> allAuctionSummaries = new ArrayList<>();

    private DashboardTab activeTab = DashboardTab.AUCTION_LIST;
    private ContentState contentState = ContentState.TAB;
    private RoleCapabilities roleCapabilities = RoleCapabilities.fromRole(null);
    private UserContext userContext;
    private String activeSearchQuery = "";
    private String activeStatusFilter = "ALL";
    private Object activeSubviewController;

    @FXML
    public void initialize() {
        client = MainApp.getGlobalClient();
        hideRoleMenuItems();
        if (client != null) {
            client.setResponseListener(this::handleServerPush);
        }
    }

    public void setupUserContext(String username, String role) {
        currentUsername = username;
        currentRole = role;
        roleCapabilities = RoleCapabilities.fromRole(role);
        userContext = new UserContext(username, role, MainApp.getCurrentUser());

        userInfoLabel.setText(username);
        userRoleLabel.setText(formatRoleHeader(role));

        showMenuForRole(role);
        setActiveMenu(DashboardTab.AUCTION_LIST);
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

    private void hideRoleMenuItems() {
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
        if (menuBidderHistoryLabel != null) {
            menuBidderHistoryLabel.setVisible(false);
            menuBidderHistoryLabel.setManaged(false);
        }
    }

    private void showMenuForRole(String role) {
        hideRoleMenuItems();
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
        } else if ("BIDDER".equalsIgnoreCase(role)) {
            if (menuBidderHistoryLabel != null) {
                menuBidderHistoryLabel.setVisible(true);
                menuBidderHistoryLabel.setManaged(true);
            }
        }
    }

    private void navigateTo(DashboardTab tab) {
        activeTab = tab;
        contentState = ContentState.TAB;
        setActiveMenu(tab);
        switch (tab) {
            case AUCTION_LIST -> mountAuctionListView();
            case SELLER_ITEMS -> mountSellerItemsView();
            case SELLER_AUCTIONS -> mountSellerAuctionsView();
            case ADMIN_USERS -> mountAdminUsersView();
            case BIDDER_HISTORY -> mountBidderHistoryView();
            default -> mountPlaceholder(tab.name());
        }
    }

    private void mountAuctionListView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/auction-list-view.fxml"));
            Parent root = loader.load();
            AuctionListViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(userContext, roleCapabilities, buildAuctionListViewModel());
            controller.bindCallbacks(dashboardCallbacks());
        } catch (IOException e) {
            showError("Lỗi tải màn hình danh sách phiên đấu giá!");
            e.printStackTrace();
        }
    }

    private void mountSellerItemsView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/seller-item-management-view.fxml"));
            Parent root = loader.load();
            SellerItemManagementViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(dashboardCallbacks(), buildSellerItemsViewModel());
        } catch (IOException e) {
            showError("Lỗi tải màn hình quản lý sản phẩm!");
            e.printStackTrace();
        }
    }

    private void mountSellerAuctionsView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/seller-auction-management-view.fxml"));
            Parent root = loader.load();
            SellerAuctionManagementViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(dashboardCallbacks(), buildSellerAuctionsViewModel());
        } catch (IOException e) {
            showError("Lỗi tải màn hình quản lý Auction!");
            e.printStackTrace();
        }
    }

    private void mountAdminUsersView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/admin-user-management-view.fxml"));
            Parent root = loader.load();
            AdminUserManagementViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(dashboardCallbacks());
        } catch (IOException e) {
            showError("Lỗi tải màn hình quản lý người dùng!");
            e.printStackTrace();
        }
    }

    private void mountBidderHistoryView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/bidder-history-view.fxml"));
            Parent root = loader.load();
            BidderHistoryViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(buildBidderHistoryViewModel());
        } catch (IOException e) {
            showError("Lỗi tải màn hình lịch sử đấu giá!");
            e.printStackTrace();
        }
    }

    private void renderActiveView() {
        if (activeSubviewController instanceof AuctionListViewController controller
                && contentState == ContentState.TAB
                && activeTab == DashboardTab.AUCTION_LIST) {
            controller.render(buildAuctionListViewModel());
        }
        if (activeSubviewController instanceof SellerItemManagementViewController controller
                && activeTab == DashboardTab.SELLER_ITEMS) {
            controller.render(buildSellerItemsViewModel());
        }
        if (activeSubviewController instanceof SellerAuctionManagementViewController controller
                && activeTab == DashboardTab.SELLER_AUCTIONS) {
            controller.render(buildSellerAuctionsViewModel());
        }
        if (activeSubviewController instanceof BidderAuctionDetailViewController controller
                && contentState == ContentState.BIDDER_AUCTION_DETAIL
                && selectedAuctionId != null) {
            BidderAuctionDetailViewModel viewModel = buildBidderDetailViewModel(selectedAuctionId);
            if (viewModel == null) {
                backToAuctionList();
                return;
            }
            controller.render(viewModel);
        }
        if (activeSubviewController instanceof BidderHistoryViewController controller
                && contentState == ContentState.TAB
                && activeTab == DashboardTab.BIDDER_HISTORY) {
            controller.render(buildBidderHistoryViewModel());
        }
    }
    private void mountPlaceholder(String title) {
        activeSubviewController = null;
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        contentHost.getChildren().setAll(label);
    }

    private DashboardCallbacks dashboardCallbacks() {
        return new DashboardCallbacks() {
            @Override
            public void onSearchChanged(String query, String status) {
                activeSearchQuery = query == null ? "" : query.trim();
                activeStatusFilter = status == null || status.isBlank() ? "ALL" : status;
                renderActiveView();
            }

            @Override
            public void onRefreshRequested() {
                loadAuctionList();
            }

            @Override
            public void onAuctionRowClicked(Long auctionId) {
                selectedAuctionId = auctionId;
                selectedAuction = findAuctionById(auctionId);
                openBidderAuctionDetail(auctionId);
            }

            @Override
            public void onDeleteAuctionRequested(Long auctionId) {
                selectedAuctionId = auctionId;
                selectedAuction = findAuctionById(auctionId);
                handleDeleteAuctionRequest(auctionId);
            }

            @Override
            public void onCreateItemRequested() {
                openCreateItemDialog(contentHost);
            }

            @Override
            public void onEditItemRequested(Long itemId) {
                openSellerItemManagementDialog(contentHost, itemId);
            }

            @Override
            public void onCreateAuctionRequested() {
                openCreateAuctionDialog(contentHost);
            }

            @Override
            public void onEditAuctionRequested(Long auctionId) {
                openSellerAuctionManagementDialog(contentHost, auctionId);
            }

            @Override
            public void onPlaceBidRequested(Long auctionId, double amount) {
                placeBid(auctionId, amount);
            }

            @Override
            public void onToggleAutoBidRequested(Long auctionId, Double maxAmountOrNull) {
                toggleAutoBid(auctionId, maxAmountOrNull);
            }

            @Override
            public void onBackRequested() {
                backToAuctionList();
            }
        };
    }

    private void openBidderAuctionDetail(Long auctionId) {
        selectedAuctionId = auctionId;
        selectedAuction = findAuctionById(auctionId);
        BidderAuctionDetailViewModel viewModel = buildBidderDetailViewModel(auctionId);
        if (viewModel == null) {
            backToAuctionList();
            return;
        }
        watchAuction(auctionId);
        contentState = ContentState.BIDDER_AUCTION_DETAIL;
        setActiveMenu(DashboardTab.AUCTION_LIST);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/bidder-auction-detail-view.fxml"));
            Parent root = loader.load();
            BidderAuctionDetailViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(dashboardCallbacks(), viewModel, roleCapabilities.canPlaceBid());
        } catch (IOException e) {
            showError("Lỗi tải màn hình chi tiết phòng đấu giá!");
            e.printStackTrace();
        }
    }

    private void handleDeleteAuctionRequest(Long auctionId) {
        if (auctionId == null) {
            showError("Vui lòng chọn phiên đấu giá cần hủy!");
            return;
        }
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        DialogStyleUtil.styleAlert(confirmAlert);
        confirmAlert.setTitle("Xác nhận hủy phiên");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("Bạn có chắc chắn muốn hủy / xóa phiên đấu giá này không?");
        confirmAlert.showAndWait().ifPresent(buttonType -> {
            if (buttonType != javafx.scene.control.ButtonType.OK) {
                return;
            }
            client.sendRequestWithTimeout(new CancelAuctionRequest(auctionId), response -> {
                Platform.runLater(() -> {
                    if (response instanceof com.auction.network.dto.SuccessResponse) {
                        showInfo("Thành công", "Đã hủy phiên đấu giá thành công!");
                        loadAuctionList();
                    } else if (response instanceof ErrorResponse error) {
                        showError("Lỗi: " + error.message());
                    } else {
                        showError("Phản hồi không hợp lệ!");
                    }
                });
            }, TIMEOUT_SECONDS);
        });
    }

    private void openCreateItemDialog(Node ownerNode) {
        if (ownerNode == null || ownerNode.getScene() == null) {
            showError("Không thể mở dialog tạo sản phẩm!");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/create-item-dialog.fxml"));
            Parent root = loader.load();
            CreateItemDialogController controller = loader.getController();
            controller.setOnSuccessCallback(this::loadItemList);
            Stage dialogStage = new Stage();
            dialogStage.setTitle("Tạo sản phẩm mới");
            dialogStage.initOwner(ownerNode.getScene().getWindow());
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            DialogStyleUtil.configureCustomDialogStage(dialogStage, scene, root);
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Lỗi tải dialog tạo sản phẩm!");
            e.printStackTrace();
        }
    }

    private void openCreateAuctionDialog(Node ownerNode) {
        if (ownerNode == null || ownerNode.getScene() == null) {
            showError("Không thể mở dialog tạo phiên đấu giá!");
            return;
        }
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
            dialogStage.initOwner(ownerNode.getScene().getWindow());
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            DialogStyleUtil.configureCustomDialogStage(dialogStage, scene, root);
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Lỗi tải dialog tạo phiên đấu giá!");
            e.printStackTrace();
        }
    }

    private SellerItemsViewModel buildSellerItemsViewModel() {
        return new SellerItemsViewModel(getOwnedCachedItems(), getAssignedItemIds());
    }

    private void openSellerItemManagementDialog(Node ownerNode, Long selectedItemId) {
        if (ownerNode == null || ownerNode.getScene() == null) {
            showError("Khong the mo dialog quan ly san pham!");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/seller-item-management-dialog.fxml"));
            Parent root = loader.load();
            SellerItemManagementController controller = loader.getController();
            controller.setup(getOwnedCachedItems(), getAssignedItemIds(), this::loadItemList);
            controller.selectItem(selectedItemId);
            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quan ly san pham");
            dialogStage.initOwner(ownerNode.getScene().getWindow());
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            DialogStyleUtil.configureCustomDialogStage(dialogStage, scene, root);
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Loi tai dialog quan ly san pham!");
            e.printStackTrace();
        }
    }

    private void openSellerAuctionManagementDialog(Node ownerNode, Long selectedAuctionId) {
        if (ownerNode == null || ownerNode.getScene() == null) {
            showError("Khong the mo dialog quan ly Auction!");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/seller-auction-management-dialog.fxml"));
            Parent root = loader.load();
            SellerAuctionManagementController controller = loader.getController();
            controller.setup(
                    allAuctionSummaries == null ? List.of() : allAuctionSummaries,
                    getOwnedItemIds(),
                    Map.copyOf(auctionDisplayIds),
                    this::loadAuctionList
            );
            controller.selectAuction(selectedAuctionId);
            Stage dialogStage = new Stage();
            dialogStage.setTitle("Quan ly Auction");
            dialogStage.initOwner(ownerNode.getScene().getWindow());
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            DialogStyleUtil.configureCustomDialogStage(dialogStage, scene, root);
            dialogStage.setScene(scene);
            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("Loi tai dialog quan ly Auction!");
            e.printStackTrace();
        }
    }

    private BidderHistoryViewModel buildBidderHistoryViewModel() {
        if (allAuctionSummaries == null || allAuctionSummaries.isEmpty()) {
            return new BidderHistoryViewModel(List.of());
        }
        Long currentUserId = MainApp.getCurrentUser() == null ? null : MainApp.getCurrentUser().getId();
        if (currentUserId == null) {
            return new BidderHistoryViewModel(List.of());
        }
        List<AuctionRowViewModel> rows = allAuctionSummaries.stream()
                .filter(summary -> summary != null && summary.auction() != null && summary.auction().getBids() != null)
                .filter(summary -> summary.auction().getBids().stream()
                        .anyMatch(bid -> bid != null && currentUserId.equals(bid.getBidderId())))
                .map(this::toAuctionRowViewModel)
                .toList();
        return new BidderHistoryViewModel(rows);
    }

    private SellerAuctionsViewModel buildSellerAuctionsViewModel() {
        return new SellerAuctionsViewModel(
                allAuctionSummaries == null ? List.of() : List.copyOf(allAuctionSummaries),
                getOwnedItemIds(),
                Map.copyOf(auctionDisplayIds)
        );
    }

    private List<Item> getOwnedCachedItems() {
        Long ownerId = MainApp.getCurrentUser() == null ? null : MainApp.getCurrentUser().getId();
        if (ownerId == null) {
            return List.of();
        }
        return MainApp.getCachedItems().stream()
                .filter(item -> item != null && ownerId.equals(item.getOwnerId()))
                .toList();
    }

    private java.util.Set<Long> getOwnedItemIds() {
        return getOwnedCachedItems().stream()
                .map(Item::getId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
    }

    private java.util.Set<Long> getAssignedItemIds() {
        if (allAuctionSummaries == null || allAuctionSummaries.isEmpty()) {
            return java.util.Set.of();
        }
        return allAuctionSummaries.stream()
                .map(AuctionSummary::auction)
                .filter(java.util.Objects::nonNull)
                .map(Auction::getItemId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
    }

    private void placeBid(Long auctionId, double amount) {
        if (auctionId == null) {
            showError("Không tìm thấy phiên đấu giá để đặt giá!");
            return;
        }
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }
        client.sendRequestWithTimeout(new com.auction.network.dto.PlaceBidRequest(auctionId, amount), response -> {
            Platform.runLater(() -> {
                if (response instanceof com.auction.network.dto.SuccessResponse) {
                    selectedAuctionId = auctionId;
                    loadAuctionList();
                } else if (response instanceof ErrorResponse error) {
                    showError(error.message());
                } else {
                    showError("Phản hồi đặt giá không hợp lệ!");
                }
            });
        }, TIMEOUT_SECONDS);
    }

    private void toggleAutoBid(Long auctionId, Double maxAmountOrNull) {
        if (auctionId == null) {
            showError("Không tìm thấy phiên đấu giá để bật Auto-bid!");
            return;
        }
        if (client == null || !client.isConnected()) {
            showError("Client không khả dụng!");
            return;
        }
        if (maxAmountOrNull == null) {
            client.sendRequestWithTimeout(
                    new com.auction.network.dto.SetAutoBidRequest(auctionId, 0.0),
                    response -> Platform.runLater(() -> {
                        if (response instanceof com.auction.network.dto.SuccessResponse) {
                            localAutoBids.remove(auctionId);
                            renderActiveView();
                        } else if (response instanceof ErrorResponse error) {
                            showError(error.message());
                        } else {
                            showError("Phản hồi Auto-bid không hợp lệ!");
                        }
                    }),
                    TIMEOUT_SECONDS
            );
            return;
        }
        client.sendRequestWithTimeout(
                new com.auction.network.dto.SetAutoBidRequest(auctionId, maxAmountOrNull),
                response -> Platform.runLater(() -> {
                    if (response instanceof com.auction.network.dto.SuccessResponse) {
                        localAutoBids.put(auctionId, maxAmountOrNull);
                        renderActiveView();
                    } else if (response instanceof ErrorResponse error) {
                        showError(error.message());
                    } else {
                        showError("Phản hồi Auto-bid không hợp lệ!");
                    }
                }),
                TIMEOUT_SECONDS
        );
    }

    private void backToAuctionList() {
        AuctionListViewModel latestListViewModel = buildAuctionListViewModel();
        activeTab = DashboardTab.AUCTION_LIST;
        contentState = ContentState.TAB;
        setActiveMenu(DashboardTab.AUCTION_LIST);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/com/auction/client/view/subview/auction-list-view.fxml"));
            Parent root = loader.load();
            AuctionListViewController controller = loader.getController();
            activeSubviewController = controller;
            contentHost.getChildren().setAll(root);
            controller.onEnter(userContext, roleCapabilities, latestListViewModel);
            controller.bindCallbacks(dashboardCallbacks());
        } catch (IOException e) {
            showError("Lỗi tải màn hình danh sách phiên đấu giá!");
            e.printStackTrace();
        }
    }

    private BidderAuctionDetailViewModel buildBidderDetailViewModel(Long auctionId) {
        Auction auction = findAuctionById(auctionId);
        if (auctionId != null && auction == null) {
            return null;
        }
        if (auction == null) {
            auction = selectedAuction;
        }
        if (auction == null) {
            return null;
        }
        selectedAuction = auction;
        Item item = MainApp.getCachedItem(auction.getItemId());
        String itemName = item != null ? item.getName() : "Item #" + auction.getItemId();
        String category = item == null ? "N/A" : item.getItemType();
        String description = item == null || item.getDescription() == null || item.getDescription().isBlank()
                ? "Không có mô tả"
                : item.getDescription();
        double currentPrice = getCurrentPrice(auction);
        double minStep = getMinStep(auction);
        double startingPrice = auction.getStartingPrice();
        Double autoBidMax = localAutoBids.get(auction.getId());
        return new BidderAuctionDetailViewModel(
                auction.getId(),
                getAuctionDisplayId(auction),
                itemName,
                MoneyFormatter.formatCompactVnd(currentPrice),
                MoneyFormatter.formatVnd(currentPrice),
                "Giá hiện tại:",
                minStep > 0 ? MoneyFormatter.formatCompactVnd(minStep) : "N/A",
                minStep > 0 ? MoneyFormatter.formatVnd(minStep) : null,
                formatStatusText(auction.getStatus() == null ? null : auction.getStatus().toString()),
                category,
                MoneyFormatter.formatCompactVnd(startingPrice),
                MoneyFormatter.formatVnd(startingPrice),
                description,
                buildChartPoints(auction),
                buildBidHistoryRows(auction),
                autoBidMax != null,
                autoBidMax == null ? "" : String.valueOf(autoBidMax)
        );
    }

    private List<BidderAuctionDetailViewModel.ChartPoint> buildChartPoints(Auction auction) {
        List<Bid> bids = sortedBidsAscending(auction);
        if (bids.isEmpty()) {
            return List.of(new BidderAuctionDetailViewModel.ChartPoint(
                    0,
                    auction.getStartingPrice(),
                    "Lượt 0 - Giá " + MoneyFormatter.formatVnd(auction.getStartingPrice())
            ));
        }
        List<BidderAuctionDetailViewModel.ChartPoint> points = new ArrayList<>();
        for (int i = 0; i < bids.size(); i++) {
            Bid bid = bids.get(i);
            points.add(new BidderAuctionDetailViewModel.ChartPoint(
                    i + 1,
                    bid.getAmount(),
                    "Lượt " + (i + 1) + " - Giá " + MoneyFormatter.formatVnd(bid.getAmount())
            ));
        }
        return points;
    }

    private List<BidHistoryRowViewModel> buildBidHistoryRows(Auction auction) {
        List<Bid> sortedBids = sortedBidsDescending(auction);
        if (sortedBids.isEmpty()) {
            return List.of();
        }
        List<BidHistoryRowViewModel> rows = new ArrayList<>();
        for (int i = 0; i < sortedBids.size(); i++) {
            Bid bid = sortedBids.get(i);
            rows.add(new BidHistoryRowViewModel(
                    formatBidderName(bid.getBidderId()),
                    MoneyFormatter.formatCompactVnd(bid.getAmount()),
                    MoneyFormatter.formatVnd(bid.getAmount()),
                    i == 0
            ));
        }
        return rows;
    }

    private List<Bid> sortedBidsAscending(Auction auction) {
        if (auction == null || auction.getBids() == null || auction.getBids().isEmpty()) {
            return List.of();
        }
        return auction.getBids().stream()
                .filter(java.util.Objects::nonNull)
                .sorted(java.util.Comparator.comparing(Bid::getTime,
                        java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                .toList();
    }

    private List<Bid> sortedBidsDescending(Auction auction) {
        if (auction == null || auction.getBids() == null || auction.getBids().isEmpty()) {
            return List.of();
        }
        return auction.getBids().stream()
                .filter(java.util.Objects::nonNull)
                .sorted(java.util.Comparator.comparing(Bid::getTime,
                        java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())).reversed())
                .toList();
    }

    private String formatBidderName(Long bidderId) {
        if (bidderId == null) {
            return "Ẩn danh";
        }
        for (AuctionSummary summary : allAuctionSummaries) {
            if (summary != null) {
                if (summary.bidderNamesById() != null && summary.bidderNamesById().containsKey(bidderId)) {
                    String name = summary.bidderNamesById().get(bidderId);
                    if (name != null && !name.isBlank()) {
                        return name;
                    }
                }
            }
        }
        for (AuctionSummary summary : allAuctionSummaries) {
            if (summary != null && bidderId.equals(summary.highestBidderId())
                    && summary.highestBidderName() != null && !summary.highestBidderName().isBlank()) {
                return summary.highestBidderName();
            }
        }
        return "User " + bidderId;
    }


    private double getCurrentPrice(Auction auction) {
        if (auction == null) {
            return 0d;
        }
        return allAuctionSummaries.stream()
                .filter(summary -> summary != null && summary.auction() != null
                        && auction.getId() != null && auction.getId().equals(summary.auction().getId()))
                .map(AuctionSummary::currentAmount)
                .findFirst()
                .orElseGet(() -> {
                    List<Bid> bids = sortedBidsAscending(auction);
                    return bids.isEmpty() ? auction.getStartingPrice() : bids.get(bids.size() - 1).getAmount();
                });
    }

    private double getMinStep(Auction auction) {
        return auction == null ? 0d : auction.getMinStep();
    }

    private void watchAuction(Long auctionId) {
        if (auctionId == null || safeIdEquals(watchedAuctionId, auctionId) || client == null || !client.isConnected()) {
            watchedAuctionId = auctionId;
            return;
        }
        watchedAuctionId = auctionId;
        client.sendRequestWithTimeout(new com.auction.network.dto.WatchAuctionRequest(auctionId), response -> {
            if (response instanceof ErrorResponse error) {
                Platform.runLater(() -> showError(error.message()));
            }
        }, TIMEOUT_SECONDS);
    }

    private boolean safeIdEquals(Long left, Long right) {
        return left != null && left.equals(right);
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
            syncSellerAuctionDialog(auctionSummaries);
            if (contentHost != null) {
                if (contentHost.getChildren().isEmpty()) {
                    navigateTo(DashboardTab.AUCTION_LIST);
                } else {
                    renderActiveView();
                }
            }
        } else if (response instanceof ErrorResponse error) {
            showError(error.message());
        } else {
            showError("Phản hồi danh sách phiên đấu giá không hợp lệ!");
        }
    }

    private void rebuildAuctionDisplayIds(List<AuctionSummary> auctionSummaries) {
        auctionDisplayIds.clear();
        auctionDisplayIds.putAll(AuctionDisplayIds.buildFromSummaries(auctionSummaries));
    }

    private void syncSellerAuctionDialog(List<AuctionSummary> auctionSummaries) {
    }

    private AuctionListViewModel buildAuctionListViewModel() {
        List<AuctionRowViewModel> rows = filteredAuctionSummaries().stream()
                .map(this::toAuctionRowViewModel)
                .toList();
        return new AuctionListViewModel(
                rows,
                activeSearchQuery,
                activeStatusFilter,
                selectedAuctionId,
                roleCapabilities.canDeleteAuction()
        );
    }

    private List<AuctionSummary> filteredAuctionSummaries() {
        if (allAuctionSummaries == null) {
            return List.of();
        }
        String query = activeSearchQuery == null ? "" : activeSearchQuery.trim().toLowerCase();
        String status = activeStatusFilter == null ? "ALL" : activeStatusFilter;
        return allAuctionSummaries.stream()
                .filter(summary -> summary != null && summary.auction() != null)
                .filter(summary -> status == null
                        || "ALL".equals(status)
                        || summary.auction().getStatus().toString().equalsIgnoreCase(status))
                .filter(summary -> matchesSearch(summary.auction(), query))
                .toList();
    }

    private AuctionRowViewModel toAuctionRowViewModel(AuctionSummary summary) {
        Auction auction = summary.auction();
        Item item = MainApp.getCachedItem(auction.getItemId());
        String itemName = item != null ? item.getName() : "Item #" + auction.getItemId();
        String timeText = auction.getEndTime() == null
                ? "N/A"
                : auction.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm dd/MM"));
        double currentPrice = summary.currentAmount();
        String minStep = formatMinStep(auction);
        return new AuctionRowViewModel(
                auction.getId(),
                getAuctionDisplayId(auction),
                itemName,
                MoneyFormatter.formatCompactVnd(currentPrice),
                MoneyFormatter.formatVnd(currentPrice),
                formatLeader(summary),
                minStep,
                "N/A".equals(minStep) ? null : MoneyFormatter.formatVnd(auction.getMinStep()),
                timeText,
                formatStatusText(auction.getStatus().toString()),
                auction
        );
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

    private Auction findAuctionById(Long auctionId) {
        if (auctionId == null || allAuctionSummaries == null) {
            return null;
        }
        return allAuctionSummaries.stream()
                .map(AuctionSummary::auction)
                .filter(auction -> auction != null && auctionId.equals(auction.getId()))
                .findFirst()
                .orElse(null);
    }

    private String formatMinStep(Auction auction) {
        double minStep = auction.getMinStep();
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

    private void handleServerPush(Object response) {
        if (response instanceof BidUpdateResponse) {
            Platform.runLater(this::loadAuctionList);
        } else if (response instanceof AutoBidOutbidResponse outbid) {
            handleAutoBidOutbidResponse(outbid.getAuctionId(), outbid.getCurrentPrice(),
                    outbid.getNextBidAmount(), outbid.getMaxAmount(), outbid.isLeader());
            Platform.runLater(this::renderActiveView);
        } else if (response instanceof AuctionUpdateResponse auctionUpdate) {
            if (contentState == ContentState.BIDDER_AUCTION_DETAIL
                    && selectedAuctionId != null
                    && selectedAuctionId.equals(auctionUpdate.auctionId())
                    && "DELETED".equals(auctionUpdate.eventType())) {
                Platform.runLater(this::backToAuctionList);
                return;
            }
            String eventType = auctionUpdate.eventType();
            if ("CREATED".equals(eventType) || "DELETED".equals(eventType)) {
                Platform.runLater(this::loadItemList);
            } else if ("ANTI_SNIPING_EXTENDED".equals(eventType)) {
                Platform.runLater(() -> {
                    loadAuctionList();
                    if (selectedAuction != null
                            && selectedAuction.getId() != null
                            && selectedAuction.getId().equals(auctionUpdate.auctionId())) {
                        showInfo(
                                "Anti-sniping",
                                "Auction has been extended by "
                                        + AppConstant.ANTI_SNIPING_EXTENSION_SECONDS
                                        + " seconds."
                        );
                    }
                });
            } else {
                Platform.runLater(this::loadAuctionList);
            }
        } else if (response instanceof NotificationResponse notification) {
            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                DialogStyleUtil.styleAlert(alert);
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

    public void handleAutoBidOutbidResponse(Long outbidAuctionId, double currentPrice,
                                            double serverNextBid, double serverMaxAmount, boolean isLeader) {
        Platform.runLater(() -> {
            String maxAmountStr = (serverMaxAmount > 0) ? String.valueOf(serverMaxAmount) : "N/A";
            localAutoBids.remove(outbidAuctionId);
            renderActiveView();

            double nextBid = serverNextBid;
            if (nextBid <= 0) {
                double dynamicIncrement = com.auction.util.BidIncrementUtil.calculateIncrement(currentPrice);
                double minStep = 0.0;
                Auction auction = findAuctionById(outbidAuctionId);
                if (auction != null) {
                    minStep = auction.getMinStep();
                }
                double actualStep = Math.max(dynamicIncrement, minStep);
                nextBid = currentPrice + actualStep;
            }

            final double finalNextBid = nextBid;
            final String finalMaxAmountStr = maxAmountStr;
            javafx.animation.PauseTransition delay =
                    new javafx.animation.PauseTransition(
                            javafx.util.Duration.millis(OUTBID_DIALOG_DELAY_MS));
            delay.setOnFinished(event -> {
                Platform.runLater(() -> showOutbidDialog(outbidAuctionId, finalNextBid, finalMaxAmountStr));
            });
            delay.play();
        });
    }

    private void showOutbidDialog(Long auctionId, double nextBid, String maxAmountStr) {
        javafx.scene.control.TextInputDialog dialog = new javafx.scene.control.TextInputDialog();
        DialogStyleUtil.styleDialog(dialog);
        dialog.setTitle("Thông báo Auto-bid");
        dialog.setHeaderText("Kết thúc Auto-bid!");
        dialog.setContentText("Để tiếp tục Auto-bid, mức giá tối thiểu cần đặt là " + nextBid + " VND,\n"
                + "nhưng mức này đã vượt quá giới hạn tối đa bạn cài đặt (" + maxAmountStr + " VND).\n\n"
                + "Nếu muốn tiếp tục, vui lòng nhập giá tối đa mới:");

        dialog.showAndWait().ifPresentOrElse(newMaxStr -> {
            if (newMaxStr == null || newMaxStr.trim().isEmpty()) {
                showError("Giá nhập vào không hợp lệ, vui lòng thử lại.");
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

                client.sendRequestWithTimeout(new com.auction.network.dto.SetAutoBidRequest(auctionId, newMax), res -> {
                    Platform.runLater(() -> {
                        if (res instanceof com.auction.network.dto.SuccessResponse) {
                            localAutoBids.put(auctionId, newMax);
                            renderActiveView();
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
            localAutoBids.remove(auctionId);
            renderActiveView();
        });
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
    private void handleSellerItemsMenuClick(MouseEvent event) {
        navigateTo(DashboardTab.SELLER_ITEMS);
    }

    @FXML
    private void handleSellerAuctionsMenuClick(MouseEvent event) {
        navigateTo(DashboardTab.SELLER_AUCTIONS);
    }

    @FXML
    private void handleManageUsers() {
        navigateTo(DashboardTab.ADMIN_USERS);
    }

    @FXML
    private void handleDashboardMenuClick(MouseEvent event) {
        navigateTo(DashboardTab.AUCTION_LIST);
    }

    @FXML
    private void handleBidderHistoryMenuClick(MouseEvent event) {
        navigateTo(DashboardTab.BIDDER_HISTORY);
    }

    private void setActiveMenu(DashboardTab tab) {
        if (menuDashboardLabel != null) {
            setMenuActive(menuDashboardLabel, tab == DashboardTab.AUCTION_LIST);
        }
        if (menuSellerItemsLabel != null) {
            setMenuActive(menuSellerItemsLabel, tab == DashboardTab.SELLER_ITEMS);
        }
        if (menuSellerAuctionsLabel != null) {
            setMenuActive(menuSellerAuctionsLabel, tab == DashboardTab.SELLER_AUCTIONS);
        }
        if (menuAdminUsersLabel != null) {
            setMenuActive(menuAdminUsersLabel, tab == DashboardTab.ADMIN_USERS);
        }
        if (menuBidderHistoryLabel != null) {
            setMenuActive(menuBidderHistoryLabel, tab == DashboardTab.BIDDER_HISTORY);
        }
    }

    private void setMenuActive(HBox menu, boolean active) {
        if (active) {
            if (!menu.getStyleClass().contains("active")) {
                menu.getStyleClass().add("active");
            }
        } else {
            menu.getStyleClass().remove("active");
        }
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
}
