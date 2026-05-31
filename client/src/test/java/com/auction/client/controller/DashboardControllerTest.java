package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.client.controller.dashboard.DashboardTab;
import com.auction.client.controller.dashboard.RoleCapabilities;
import com.auction.client.controller.dashboard.viewmodel.AuctionListViewModel;
import com.auction.client.controller.dashboard.viewmodel.AuctionRowViewModel;
import com.auction.client.controller.dashboard.viewmodel.SellerAuctionsViewModel;
import com.auction.client.controller.dashboard.viewmodel.SellerItemsViewModel;
import com.auction.client.controller.dashboard.ContentState;
import com.auction.client.controller.dashboard.viewmodel.BidderAuctionDetailViewModel;
import com.auction.client.controller.subview.AdminUserManagementViewController;
import com.auction.client.controller.subview.BidderAuctionDetailViewController;
import com.auction.client.controller.subview.SellerAuctionManagementViewController;
import com.auction.client.controller.subview.SellerItemManagementViewController;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.model.User;
import com.auction.network.dto.AuctionSummary;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DashboardControllerTest {

    @AfterEach
    void tearDown() throws Exception {
        MainApp.replaceCachedItems(List.of());
        setCurrentUser(null);
    }

    @Test
    void rebuildAuctionDisplayIdsAssignsSequentialIdsAfterSorting() throws Exception {
        DashboardController controller = new DashboardController();
        Auction auction10 = auction(10L, 100L, AuctionStatus.OPEN, 500, 50);
        Auction auction3 = auction(3L, 200L, AuctionStatus.RUNNING, 700, 20);

        invoke(controller, "rebuildAuctionDisplayIds", List.of(
                summary(auction10, null, null, 500),
                summary(auction3, null, null, 700)
        ));

        assertEquals("1", invoke(controller, "getAuctionDisplayId", auction3));
        assertEquals("2", invoke(controller, "getAuctionDisplayId", auction10));
    }

    @Test
    void matchesSearchChecksItemNameDisplayIdAndItemId() throws Exception {
        DashboardController controller = new DashboardController();
        Auction auction = auction(7L, 11L, AuctionStatus.OPEN, 1000, 100);
        Item item = new Art(11L, "Laptop Pro", "High end", 1000, 1L);
        MainApp.cacheItem(item);
        invoke(controller, "rebuildAuctionDisplayIds", List.of(summary(auction, null, null, 1000)));

        assertTrue((boolean) invoke(controller, "matchesSearch", auction, "laptop"));
        assertTrue((boolean) invoke(controller, "matchesSearch", auction, "1"));
        assertTrue((boolean) invoke(controller, "matchesSearch", auction, "11"));
        assertFalse((boolean) invoke(controller, "matchesSearch", auction, "camera"));
    }

    @Test
    void formatLeaderPrefersNameThenIdThenFallback() throws Exception {
        DashboardController controller = new DashboardController();

        assertEquals("Alice", invoke(controller, "formatLeader",
                summary(auction(1L, 1L, AuctionStatus.OPEN, 100, 10), 9L, "Alice", 100)));
        assertEquals("User 9", invoke(controller, "formatLeader",
                summary(auction(1L, 1L, AuctionStatus.OPEN, 100, 10), 9L, " ", 100)));
    }

    @Test
    void formatBidderNameLooksUpInBidderNamesById() throws Exception {
        DashboardController controller = new DashboardController();

        Auction auction = auction(1L, 1L, AuctionStatus.RUNNING, 100, 10);
        AuctionSummary summary = new AuctionSummary(
                auction,
                9L,
                "Alice",
                100,
                Map.of(8L, "Bob", 9L, "Alice")
        );

        setField(controller, "allAuctionSummaries", List.of(summary));

        assertEquals("Bob", invoke(controller, "formatBidderName", 8L));
        assertEquals("Alice", invoke(controller, "formatBidderName", 9L));
        assertEquals("User 7", invoke(controller, "formatBidderName", 7L));
        assertEquals("Ẩn danh", invoke(controller, "formatBidderName", (Long) null));
    }


    @Test
    void formatMinStepReturnsFormattedMoneyOrNa() throws Exception {
        DashboardController controller = new DashboardController();

        assertEquals("2.500 VND", invoke(controller, "formatMinStep",
                auction(1L, 1L, AuctionStatus.OPEN, 1000, 2500)));
        assertEquals("N/A", invoke(controller, "formatMinStep",
                auction(1L, 1L, AuctionStatus.OPEN, 1000, 0)));
    }

    @Test
    void getAuctionDisplayIdReturnsNaWhenAuctionMissing() throws Exception {
        DashboardController controller = new DashboardController();

        assertEquals("N/A", invoke(controller, "getAuctionDisplayId", new Object[] {null}));
        assertEquals("N/A", invoke(controller, "getAuctionDisplayId",
                auction(null, 1L, AuctionStatus.OPEN, 100, 10)));
    }

    @Test
    void buildAuctionListViewModelMapsRowsAndCarriesSelectionAndDeleteCapability() throws Exception {
        DashboardController controller = new DashboardController();
        MainApp.replaceCachedItems(List.of(
                new Art(10L, "Painting A", "Desc A", 1000, 1L),
                new Art(20L, "Painting B", "Desc B", 2000, 1L)
        ));
        Auction auctionA = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50);
        Auction auctionB = auction(2L, 20L, AuctionStatus.FINISHED, 2000, 100);
        setField(controller, "allAuctionSummaries", List.of(
                summary(auctionA, 5L, "Alice", 1200),
                summary(auctionB, null, null, 2000)
        ));
        invoke(controller, "rebuildAuctionDisplayIds", List.of(
                summary(auctionA, 5L, "Alice", 1200),
                summary(auctionB, null, null, 2000)
        ));
        setField(controller, "selectedAuctionId", 2L);
        setField(controller, "activeSearchQuery", "");
        setField(controller, "activeStatusFilter", "ALL");
        setField(controller, "roleCapabilities", RoleCapabilities.fromRole("ADMIN"));

        AuctionListViewModel vm = (AuctionListViewModel) invoke(controller, "buildAuctionListViewModel");

        assertEquals(2, vm.rows().size());
        assertEquals(2L, vm.selectedAuctionId());
        assertTrue(vm.showDeleteAction());
        AuctionRowViewModel row = vm.rows().get(0);
        assertNotNull(row.auction());
        assertNotNull(row.currentPrice());
        assertNotNull(row.currentPriceTooltip());
        assertNotNull(row.displayId());
    }

    @Test
    void buildAuctionListViewModelAppliesStatusAndSearchFilters() throws Exception {
        DashboardController controller = new DashboardController();
        MainApp.replaceCachedItems(List.of(
                new Art(10L, "Painting A", "Desc A", 1000, 1L),
                new Art(20L, "Camera B", "Desc B", 2000, 1L)
        ));
        Auction openAuction = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50);
        Auction finishedAuction = auction(2L, 20L, AuctionStatus.FINISHED, 2000, 100);
        setField(controller, "allAuctionSummaries", List.of(
                summary(openAuction, null, null, 1000),
                summary(finishedAuction, null, null, 2000)
        ));

        setField(controller, "activeStatusFilter", "FINISHED");
        setField(controller, "activeSearchQuery", "camera");
        AuctionListViewModel vm = (AuctionListViewModel) invoke(controller, "buildAuctionListViewModel");

        assertEquals(1, vm.rows().size());
        assertSame(finishedAuction, vm.rows().get(0).auction());
    }

    @Test
    void setActiveMenuTogglesSidebarActiveClassByTab() throws Exception {
        DashboardController controller = new DashboardController();
        HBox dashboard = new HBox();
        HBox sellerItems = new HBox();
        HBox sellerAuctions = new HBox();
        HBox adminUsers = new HBox();
        HBox bidderHistory = new HBox();
        setField(controller, "menuDashboardLabel", dashboard);
        setField(controller, "menuSellerItemsLabel", sellerItems);
        setField(controller, "menuSellerAuctionsLabel", sellerAuctions);
        setField(controller, "menuAdminUsersLabel", adminUsers);
        setField(controller, "menuBidderHistoryLabel", bidderHistory);

        invoke(controller, "setActiveMenu", DashboardTab.SELLER_AUCTIONS);

        assertFalse(dashboard.getStyleClass().contains("active"));
        assertFalse(sellerItems.getStyleClass().contains("active"));
        assertTrue(sellerAuctions.getStyleClass().contains("active"));
        assertFalse(adminUsers.getStyleClass().contains("active"));
        assertFalse(bidderHistory.getStyleClass().contains("active"));
    }

    @Test
    void dashboardViewFxmlLoadsSuccessfully() throws Exception {
        FXMLLoader loader = new FXMLLoader(
                DashboardControllerTest.class.getResource("/com/auction/client/view/dashboard-view.fxml")
        );
        Parent root = loader.load();

        assertTrue(root instanceof javafx.scene.layout.AnchorPane);
        assertTrue(loader.getController() instanceof DashboardController);
    }

    @Test
    void dashboardViewFxmlUsesFontIconsForSidebarMenuEntries() {
        String fxml = readResource("/com/auction/client/view/dashboard-view.fxml");

        assertTrue(fxml.contains("iconLiteral=\"fas-tachometer-alt\""));
        assertTrue(fxml.contains("iconLiteral=\"fas-box-open\""));
        assertTrue(fxml.contains("iconLiteral=\"fas-gavel\""));
        assertTrue(fxml.contains("iconLiteral=\"fas-users\""));
        assertTrue(fxml.contains("iconLiteral=\"fas-history\""));
    }

    @Test
    void dashboardFxmlContainsContentHostOnlyForMainContent() {
        String fxml = readResource("/com/auction/client/view/dashboard-view.fxml");

        assertTrue(fxml.contains("fx:id=\"contentHost\""));
        assertFalse(fxml.contains("fx:id=\"searchField\""));
        assertFalse(fxml.contains("fx:id=\"auctionTable\""));
        assertFalse(fxml.contains("#handleSearch"));
        assertFalse(fxml.contains("#handleRefreshAuctions"));
        assertFalse(fxml.contains("#handleDeleteAuction"));
        assertFalse(fxml.contains("#handleCreateItem"));
        assertFalse(fxml.contains("#handleCreateAuction"));

        assertFalse(fxml.contains("fx:id=\"bidderPanel\""));
        assertFalse(fxml.contains("fx:id=\"sellerPanel\""));
        assertFalse(fxml.contains("fx:id=\"adminPanel\""));

        assertFalse(fxml.contains("fx:id=\"detailProductName\""));
        assertFalse(fxml.contains("fx:id=\"detailDescription\""));
        assertFalse(fxml.contains("fx:id=\"startPriceLabel\""));
        assertFalse(fxml.contains("fx:id=\"currentPriceDetailLabel\""));
        assertFalse(fxml.contains("fx:id=\"minStepDetailLabel\""));
        assertFalse(fxml.contains("fx:id=\"priceBidLineChart\""));
        assertFalse(fxml.contains("fx:id=\"bidCountAxis\""));
        assertFalse(fxml.contains("fx:id=\"priceAxis\""));
        assertFalse(fxml.contains("fx:id=\"bidHistoryContainer\""));
        assertFalse(fxml.contains("fx:id=\"bidAmountField\""));
        assertFalse(fxml.contains("fx:id=\"maxPriceField\""));
        assertFalse(fxml.contains("fx:id=\"autoBidToggleButton\""));
    }

    @Test
    void dashboardFxmlBindsMenuHandlers() {
        String fxml = readResource("/com/auction/client/view/dashboard-view.fxml");

        Pattern dashboardPattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuDashboardLabel\"[^>]*onMouseClicked=\"#handleDashboardMenuClick\"[^>]*>",
                Pattern.DOTALL
        );
        Pattern sellerItemsPattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuSellerItemsLabel\"[^>]*onMouseClicked=\"#handleSellerItemsMenuClick\"[^>]*>",
                Pattern.DOTALL
        );
        Pattern sellerAuctionsPattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuSellerAuctionsLabel\"[^>]*"
                        + "onMouseClicked=\"#handleSellerAuctionsMenuClick\"[^>]*>",
                Pattern.DOTALL
        );        Pattern adminPattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuAdminUsersLabel\"[^>]*onMouseClicked=\"#handleManageUsers\"[^>]*>",
                Pattern.DOTALL
        );
        Pattern bidderHistoryPattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuBidderHistoryLabel\"[^>]*onMouseClicked=\"#handleBidderHistoryMenuClick\"[^>]*>",
                Pattern.DOTALL
        );

        assertTrue(dashboardPattern.matcher(fxml).find());
        assertTrue(sellerItemsPattern.matcher(fxml).find());
        assertTrue(sellerAuctionsPattern.matcher(fxml).find());
        assertTrue(adminPattern.matcher(fxml).find());
        assertTrue(bidderHistoryPattern.matcher(fxml).find());
    }

    @Test
    void hideRoleMenuItemsHidesRoleSpecificEntries() throws Exception {
        DashboardController controller = new DashboardController();
        HBox sellerItems = new HBox();
        HBox sellerAuctions = new HBox();
        HBox adminUsers = new HBox();
        HBox bidderHistory = new HBox();
        setField(controller, "menuSellerItemsLabel", sellerItems);
        setField(controller, "menuSellerAuctionsLabel", sellerAuctions);
        setField(controller, "menuAdminUsersLabel", adminUsers);
        setField(controller, "menuBidderHistoryLabel", bidderHistory);

        invoke(controller, "hideRoleMenuItems");

        assertFalse(sellerItems.isVisible());
        assertFalse(sellerItems.isManaged());
        assertFalse(sellerAuctions.isVisible());
        assertFalse(sellerAuctions.isManaged());
        assertFalse(adminUsers.isVisible());
        assertFalse(adminUsers.isManaged());
        assertFalse(bidderHistory.isVisible());
        assertFalse(bidderHistory.isManaged());
    }

    @Test
    void setupUserContextShowsAdminMenuOnlyForAdminRole() throws Exception {
        DashboardController controller = new DashboardController();
        setField(controller, "userInfoLabel", new Label());
        setField(controller, "userRoleLabel", new Label());
        setField(controller, "menuDashboardLabel", new HBox());
        setField(controller, "menuSellerItemsLabel", new HBox());
        setField(controller, "menuSellerAuctionsLabel", new HBox());
        setField(controller, "menuAdminUsersLabel", new HBox());
        setField(controller, "menuBidderHistoryLabel", new HBox());
        setField(controller, "client", disconnectedClient());

        controller.setupUserContext("admin", "ADMIN");

        HBox sellerItems = (HBox) getField(controller, "menuSellerItemsLabel");
        HBox sellerAuctions = (HBox) getField(controller, "menuSellerAuctionsLabel");
        HBox adminUsers = (HBox) getField(controller, "menuAdminUsersLabel");
        HBox bidderHistory = (HBox) getField(controller, "menuBidderHistoryLabel");
        assertTrue(adminUsers.isVisible());
        assertTrue(adminUsers.isManaged());
        assertFalse(sellerItems.isVisible());
        assertFalse(sellerAuctions.isVisible());
        assertFalse(bidderHistory.isVisible());
    }

    @Test
    void setupUserContextShowsSellerMenusOnlyForSellerRole() throws Exception {
        DashboardController controller = new DashboardController();
        setField(controller, "userInfoLabel", new Label());
        setField(controller, "userRoleLabel", new Label());
        setField(controller, "menuDashboardLabel", new HBox());
        setField(controller, "menuSellerItemsLabel", new HBox());
        setField(controller, "menuSellerAuctionsLabel", new HBox());
        setField(controller, "menuAdminUsersLabel", new HBox());
        setField(controller, "menuBidderHistoryLabel", new HBox());
        setField(controller, "client", disconnectedClient());

        controller.setupUserContext("seller", "SELLER");

        HBox sellerItems = (HBox) getField(controller, "menuSellerItemsLabel");
        HBox sellerAuctions = (HBox) getField(controller, "menuSellerAuctionsLabel");
        HBox adminUsers = (HBox) getField(controller, "menuAdminUsersLabel");
        HBox bidderHistory = (HBox) getField(controller, "menuBidderHistoryLabel");
        assertTrue(sellerItems.isVisible());
        assertTrue(sellerItems.isManaged());
        assertTrue(sellerAuctions.isVisible());
        assertTrue(sellerAuctions.isManaged());
        assertFalse(adminUsers.isVisible());
        assertFalse(bidderHistory.isVisible());
    }

    @Test
    void setupUserContextShowsBidderHistoryOnlyForBidderRole() throws Exception {
        DashboardController controller = new DashboardController();
        setField(controller, "userInfoLabel", new Label());
        setField(controller, "userRoleLabel", new Label());
        setField(controller, "menuDashboardLabel", new HBox());
        setField(controller, "menuSellerItemsLabel", new HBox());
        setField(controller, "menuSellerAuctionsLabel", new HBox());
        setField(controller, "menuAdminUsersLabel", new HBox());
        setField(controller, "menuBidderHistoryLabel", new HBox());
        setField(controller, "client", disconnectedClient());

        controller.setupUserContext("bidder", "BIDDER");

        HBox sellerItems = (HBox) getField(controller, "menuSellerItemsLabel");
        HBox sellerAuctions = (HBox) getField(controller, "menuSellerAuctionsLabel");
        HBox adminUsers = (HBox) getField(controller, "menuAdminUsersLabel");
        HBox bidderHistory = (HBox) getField(controller, "menuBidderHistoryLabel");
        assertTrue(bidderHistory.isVisible());
        assertTrue(bidderHistory.isManaged());
        assertFalse(sellerItems.isVisible());
        assertFalse(sellerAuctions.isVisible());
        assertFalse(adminUsers.isVisible());
    }

    @Test
    void showMenuForRoleEnablesSellerMenusForSellerRole() throws Exception {
        DashboardController controller = new DashboardController();
        HBox dashboard = new HBox();
        HBox sellerItems = new HBox();
        HBox sellerAuctions = new HBox();
        HBox adminUsers = new HBox();
        setField(controller, "menuDashboardLabel", dashboard);
        setField(controller, "menuSellerItemsLabel", sellerItems);
        setField(controller, "menuSellerAuctionsLabel", sellerAuctions);
        setField(controller, "menuAdminUsersLabel", adminUsers);

        invoke(controller, "showMenuForRole", "SELLER");

        assertTrue(dashboard.isVisible());
        assertTrue(sellerItems.isVisible());
        assertTrue(sellerAuctions.isVisible());
        assertFalse(adminUsers.isVisible());
    }

    @Test
    void mountPlaceholderSetsSimpleLabelInContentHost() throws Exception {
        DashboardController controller = new DashboardController();
        StackPane contentHost = new StackPane();
        setField(controller, "contentHost", contentHost);

        invoke(controller, "mountPlaceholder", "TEST_TAB");

        assertEquals(1, contentHost.getChildren().size());
        assertTrue(contentHost.getChildren().get(0) instanceof javafx.scene.control.Label);
        assertEquals("TEST_TAB", ((javafx.scene.control.Label) contentHost.getChildren().get(0)).getText());
    }

    @Test
    void buildSellerItemsViewModelReturnsOwnedItemsAndAssignedIds() throws Exception {
        DashboardController controller = new DashboardController();
        Art ownedFree = new Art(10L, "Owned Free", "Desc", 1000, 7L);
        Art ownedAssigned = new Art(11L, "Owned Assigned", "Desc", 1200, 7L);
        Art foreign = new Art(12L, "Foreign", "Desc", 1500, 9L);
        MainApp.replaceCachedItems(List.of(ownedFree, ownedAssigned, foreign));
        setCurrentUser(new com.auction.model.Seller(7L, "seller", "pw", "seller@mail", "addr"));
        setField(controller, "allAuctionSummaries", List.of(
                summary(auction(1L, 11L, AuctionStatus.OPEN, 1200, 50), null, null, 1200)
        ));

        SellerItemsViewModel vm = (SellerItemsViewModel) invoke(controller, "buildSellerItemsViewModel");

        assertEquals(List.of(ownedFree, ownedAssigned), vm.ownedItems());
        assertEquals(Set.of(11L), vm.assignedItemIds());
    }

    @Test
    void buildSellerAuctionsViewModelFiltersUsingOwnedItemIdsAndCopiesDisplayIds() throws Exception {
        DashboardController controller = new DashboardController();
        Art ownedItem = new Art(20L, "Owned", "Desc", 2000, 5L);
        Art foreignItem = new Art(21L, "Foreign", "Desc", 2500, 8L);
        MainApp.replaceCachedItems(List.of(ownedItem, foreignItem));
        setCurrentUser(new com.auction.model.Seller(5L, "seller", "pw", "seller@mail", "addr"));
        AuctionSummary ownedSummary = summary(auction(2L, 20L, AuctionStatus.OPEN, 2000, 100), null, null, 2100);
        AuctionSummary foreignSummary = summary(auction(3L, 21L, AuctionStatus.OPEN, 2500, 100), null, null, 2600);
        setField(controller, "allAuctionSummaries", List.of(ownedSummary, foreignSummary));
        invoke(controller, "rebuildAuctionDisplayIds", List.of(ownedSummary, foreignSummary));

        SellerAuctionsViewModel vm = (SellerAuctionsViewModel) invoke(controller, "buildSellerAuctionsViewModel");

        assertEquals(List.of(ownedSummary, foreignSummary), vm.auctionSummaries());
        assertEquals(Set.of(20L), vm.sellerItemIds());
        assertEquals("1", vm.auctionDisplayIds().get(2L));
        assertEquals("2", vm.auctionDisplayIds().get(3L));
    }

    @Test
    void sellerSubviewFxmlFilesLoadSuccessfully() throws Exception {
        FXMLLoader itemLoader = new FXMLLoader(
                DashboardControllerTest.class.getResource(
                        "/com/auction/client/view/subview/seller-item-management-view.fxml")
        );
        Parent itemRoot = itemLoader.load();
        assertNotNull(itemRoot);
        assertTrue(itemLoader.getController() instanceof SellerItemManagementViewController);

        FXMLLoader auctionLoader = new FXMLLoader(
                DashboardControllerTest.class.getResource(
                        "/com/auction/client/view/subview/seller-auction-management-view.fxml")
        );
        Parent auctionRoot = auctionLoader.load();
        assertNotNull(auctionRoot);
        assertTrue(auctionLoader.getController() instanceof SellerAuctionManagementViewController);
    }

    @Test
    void adminUserSubviewFxmlLoadsSuccessfully() throws Exception {
        FXMLLoader loader = new FXMLLoader(
                DashboardControllerTest.class.getResource(
                        "/com/auction/client/view/subview/admin-user-management-view.fxml")
        );
        Parent root = loader.load();

        assertNotNull(root);
        assertTrue(loader.getController() instanceof AdminUserManagementViewController);
    }

    @Test
    void navigateToAdminUsersMountsAdminUserSubview() throws Exception {
        DashboardController controller = new DashboardController();
        StackPane contentHost = new StackPane();
        setField(controller, "contentHost", contentHost);

        invoke(controller, "navigateTo", DashboardTab.ADMIN_USERS);

        assertEquals(1, contentHost.getChildren().size());
        assertTrue(contentHost.getChildren().get(0) instanceof Parent);
        assertTrue(getField(controller, "activeSubviewController") instanceof AdminUserManagementViewController);
    }

    @Test
    void buildBidderDetailViewModelMapsAuctionHistoryChartAndAutoBidState() throws Exception {
        DashboardController controller = new DashboardController();
        Art item = new Art(10L, "Painting A", "Desc A", 1000, 1L);
        MainApp.replaceCachedItems(List.of(item));
        Auction auction = auction(1L, 10L, AuctionStatus.RUNNING, 1000, 50);
        Bid firstBid = new Bid(101L, 1L, 5L, 1200, LocalDateTime.now().minusMinutes(2));
        Bid topBid = new Bid(102L, 1L, 6L, 1500, LocalDateTime.now().minusMinutes(1));
        auction.addBid(firstBid);
        auction.addBid(topBid);
        setField(controller, "allAuctionSummaries", List.of(summary(auction, 6L, "Bob", 1500)));
        invoke(controller, "rebuildAuctionDisplayIds", List.of(summary(auction, 6L, "Bob", 1500)));
        getLocalAutoBids(controller).put(1L, 2000d);

        BidderAuctionDetailViewModel vm =
                (BidderAuctionDetailViewModel) invoke(controller, "buildBidderDetailViewModel", 1L);

        assertNotNull(vm);
        assertEquals(1L, vm.auctionId());
        assertEquals("Painting A", vm.productName());
        assertTrue(vm.autoBidEnabled());
        assertEquals("2000.0", vm.autoBidMaxAmount());
        assertEquals(2, vm.chartPoints().size());
        assertEquals(2, vm.bidHistoryRows().size());
        assertTrue(vm.bidHistoryRows().get(0).topBid());
        assertEquals("Bob", vm.bidHistoryRows().get(0).bidderName());
    }

    @Test
    void openBidderAuctionDetailMountsDetailSubviewAndSetsBidderDetailState() throws Exception {
        DashboardController controller = new DashboardController();
        StackPane contentHost = new StackPane();
        setField(controller, "contentHost", contentHost);
        setField(controller, "currentRole", "BIDDER");
        setField(
                controller,
                "userContext",
                new com.auction.client.controller.dashboard.UserContext("bidder", "BIDDER", null)
        );
        setField(controller, "selectedAuctionId", 1L);
        MainApp.replaceCachedItems(List.of(new Art(10L, "Painting A", "Desc A", 1000, 1L)));
        Auction auction = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50);
        auction.getBids().clear();
        setField(controller, "allAuctionSummaries", List.of(summary(auction, null, null, 1000)));
        invoke(controller, "rebuildAuctionDisplayIds", List.of(summary(auction, null, null, 1000)));

        invoke(controller, "openBidderAuctionDetail", 1L);

        assertEquals(ContentState.BIDDER_AUCTION_DETAIL, getField(controller, "contentState"));
        assertEquals(1L, getField(controller, "watchedAuctionId"));
        assertEquals(1, contentHost.getChildren().size());
        assertTrue(getField(controller, "activeSubviewController") instanceof BidderAuctionDetailViewController);
    }

    @Test
    void backToAuctionListRebuildsListViewModelFromLatestStateBeforeMountingList() throws Exception {
        DashboardController controller = new DashboardController();
        StackPane contentHost = new StackPane();
        setField(controller, "contentHost", contentHost);
        setField(controller, "currentRole", "BIDDER");
        setField(controller, "roleCapabilities", RoleCapabilities.fromRole("BIDDER"));
        setField(
                controller,
                "userContext",
                new com.auction.client.controller.dashboard.UserContext("bidder", "BIDDER", null)
        );
        setField(controller, "activeSearchQuery", "camera");
        setField(controller, "activeStatusFilter", "OPEN");
        setField(controller, "selectedAuctionId", 2L);
        MainApp.replaceCachedItems(List.of(
                new Art(10L, "Painting A", "Desc A", 1000, 1L),
                new Art(20L, "Camera B", "Desc B", 2000, 1L)
        ));
        Auction oldAuction = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50);
        Auction latestAuction = auction(2L, 20L, AuctionStatus.OPEN, 2000, 100);
        setField(controller, "allAuctionSummaries", List.of(
                summary(oldAuction, null, null, 1000),
                summary(latestAuction, null, null, 2500)
        ));
        invoke(controller, "rebuildAuctionDisplayIds", List.of(
                summary(oldAuction, null, null, 1000),
                summary(latestAuction, null, null, 2500)
        ));

        invoke(controller, "backToAuctionList");

        assertEquals(ContentState.TAB, getField(controller, "contentState"));
        assertEquals(DashboardTab.AUCTION_LIST, getField(controller, "activeTab"));
        assertTrue(
                getField(controller, "activeSubviewController")
                        instanceof com.auction.client.controller.subview.AuctionListViewController
        );
        com.auction.client.controller.subview.AuctionListViewController listController =
                (com.auction.client.controller.subview.AuctionListViewController)
                        getField(controller, "activeSubviewController");
        javafx.scene.control.TableView<?> table =
                (javafx.scene.control.TableView<?>) getSubviewField(listController, "auctionTable");
        assertEquals(1, table.getItems().size());
        AuctionRowViewModel row = (AuctionRowViewModel) table.getItems().get(0);
        assertEquals(2L, row.auctionId());
        assertEquals("Camera B", row.productName());
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, Double> getLocalAutoBids(DashboardController controller) throws Exception {
        return (Map<Long, Double>) getField(controller, "localAutoBids");
    }

    private static Object getSubviewField(Object target, String fieldName) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    private static String readResource(String resourcePath) {
        try (InputStream inputStream = DashboardControllerTest.class.getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("Resource not found: " + resourcePath);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static AuctionSummary summary(
            Auction auction,
            Long highestBidderId,
            String highestBidderName,
            double currentAmount
    ) {
        return new AuctionSummary(auction, highestBidderId, highestBidderName, currentAmount, Map.of());
    }

    private static Auction auction(
            Long auctionId,
            Long itemId,
            AuctionStatus status,
            double startingPrice,
            double minStep
    ) {
        return new Auction(
                auctionId,
                itemId,
                startingPrice,
                minStep,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                status
        );
    }

    private static Object invoke(Object target, String methodName, Object... args) throws Exception {
        Method method = findMethod(target.getClass(), methodName, args.length);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static Method findMethod(Class<?> type, String methodName, int parameterCount) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == parameterCount) {
                return method;
            }
        }
        throw new IllegalArgumentException("Method not found: " + methodName + "/" + parameterCount);
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String fieldName) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void setCurrentUser(User user) throws Exception {
        MainApp.setCurrentUser(user);
    }

    private static com.auction.client.Client disconnectedClient() {
        return new com.auction.client.Client() {
            @Override
            public boolean isConnected() {
                return true;
            }

            @Override
            public void sendRequestWithTimeout(
                    Object request,
                    Consumer<Object> callback,
                    int timeoutSeconds
            ) {
                if (request instanceof com.auction.network.dto.GetItemsRequest) {
                    callback.accept(new com.auction.network.dto.GetItemsResponse(List.of()));
                    return;
                }
                if (request instanceof com.auction.network.dto.GetAuctionsRequest) {
                    callback.accept(new com.auction.network.dto.GetAuctionsResponse(List.of()));
                    return;
                }
                callback.accept(new com.auction.network.dto.SuccessResponse("ok"));
            }

            @Override
            public void close() {
            }
        };
    }
}
