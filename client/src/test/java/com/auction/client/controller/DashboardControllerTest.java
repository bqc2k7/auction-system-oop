package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.model.Bidder;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.SuccessResponse;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

class DashboardControllerTest {

    @BeforeAll
    static void startJavaFx() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException ignored) {
            latch.countDown();
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS));
    }

    @AfterEach
    void tearDown() {
        MainApp.replaceCachedItems(List.of());
    }

    @Test
    void rebuildAuctionDisplayIdsAssignsSequentialIdsAfterSorting() throws Exception {
        DashboardController controller = new DashboardController();
        Auction auction10 = auction(10L, 100L, AuctionStatus.OPEN, 500, 50, null);
        Auction auction3 = auction(3L, 200L, AuctionStatus.RUNNING, 700, 20, null);

        invoke(controller, "rebuildAuctionDisplayIds", List.of(
                summary(auction10, null, null, 500, Map.of()),
                summary(auction3, null, null, 700, Map.of())
        ));

        assertEquals("1", invoke(controller, "getAuctionDisplayId", auction3));
        assertEquals("2", invoke(controller, "getAuctionDisplayId", auction10));
    }

    @Test
    void matchesSearchChecksItemNameDisplayIdAndItemId() throws Exception {
        DashboardController controller = new DashboardController();
        Auction auction = auction(7L, 11L, AuctionStatus.OPEN, 1000, 100, null);
        Item item = new Art(11L, "Laptop Pro", "High end", 1000, 1L);
        MainApp.cacheItem(item);
        invoke(controller, "rebuildAuctionDisplayIds", List.of(summary(auction, null, null, 1000, Map.of())));

        assertTrue((boolean) invoke(controller, "matchesSearch", auction, "laptop"));
        assertTrue((boolean) invoke(controller, "matchesSearch", auction, "1"));
        assertTrue((boolean) invoke(controller, "matchesSearch", auction, "11"));
        assertFalse((boolean) invoke(controller, "matchesSearch", auction, "camera"));
    }

    @Test
    void formatLeaderPrefersNameThenIdThenFallback() throws Exception {
        DashboardController controller = new DashboardController();

        assertEquals("Alice", invoke(controller, "formatLeader",
                summary(auction(1L, 1L, AuctionStatus.OPEN, 100, 10, null), 9L, "Alice", 100, Map.of())));
        assertEquals("User 9", invoke(controller, "formatLeader",
                summary(auction(1L, 1L, AuctionStatus.OPEN, 100, 10, null), 9L, " ", 100, Map.of())));
        assertEquals("--", invoke(controller, "formatLeader",
                summary(auction(1L, 1L, AuctionStatus.OPEN, 100, 10, null), null, null, 100, Map.of())));
    }

    @Test
    void formatBidderNameUsesKnownNameAndFallsBackToUserPrefix() throws Exception {
        DashboardController controller = new DashboardController();
        setField(controller, "selectedBidderNamesById", Map.of(5L, "Bob"));

        assertEquals("Bob", invoke(controller, "formatBidderName", 5L));
        assertEquals("User 8", invoke(controller, "formatBidderName", 8L));
        assertEquals("User", invoke(controller, "formatBidderName", new Object[] {null}));
    }

    @Test
    void getCurrentPriceReturnsHighestBidOrStartingPrice() throws Exception {
        DashboardController controller = new DashboardController();
        Auction withoutBid = auction(1L, 1L, AuctionStatus.OPEN, 1000, 50, null);
        Auction withBid = auction(2L, 2L, AuctionStatus.RUNNING, 1000, 50,
                new Bid(1L, 2L, 3L, 1500, LocalDateTime.now()));

        assertEquals(1000.0, (double) invoke(controller, "getCurrentPrice", withoutBid));
        assertEquals(1500.0, (double) invoke(controller, "getCurrentPrice", withBid));
    }

    @Test
    void formatMinStepReturnsFormattedMoneyOrNa() throws Exception {
        DashboardController controller = new DashboardController();

        assertEquals("2.500 VND", invoke(controller, "formatMinStep",
                auction(1L, 1L, AuctionStatus.OPEN, 1000, 2500, null)));
        assertEquals("N/A", invoke(controller, "formatMinStep",
                auction(1L, 1L, AuctionStatus.OPEN, 1000, 0, null)));
    }

    @Test
    void getAssignedItemIdsReturnsUniqueIdsFromAvailableAuctions() throws Exception {
        DashboardController controller = new DashboardController();
        setField(controller, "allAuctionSummaries", List.of(
                summary(auction(1L, 10L, AuctionStatus.OPEN, 100, 10, null), null, null, 100, Map.of()),
                summary(auction(2L, 10L, AuctionStatus.RUNNING, 150, 20, null), null, null, 200, Map.of()),
                summary(auction(3L, 20L, AuctionStatus.FINISHED, 300, 30, null), null, null, 350, Map.of())
        ));

        @SuppressWarnings("unchecked")
        Set<Long> assignedIds = (Set<Long>) invoke(controller, "getAssignedItemIds");

        assertEquals(Set.of(10L, 20L), assignedIds);
    }

    @Test
    void getAuctionDisplayIdReturnsNaWhenAuctionMissing() throws Exception {
        DashboardController controller = new DashboardController();

        assertEquals("N/A", invoke(controller, "getAuctionDisplayId", new Object[] {null}));
        assertEquals("N/A", invoke(controller, "getAuctionDisplayId",
                auction(null, 1L, AuctionStatus.OPEN, 100, 10, null)));
    }

    @Test
    void updateTableViewRestoresSelectedAuctionWhenItStillExists() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            Auction auctionA = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50, null);
            Auction auctionB = auction(2L, 20L, AuctionStatus.OPEN, 2000, 50, null);
            MainApp.replaceCachedItems(List.of(
                    new Art(10L, "Painting A", "Desc A", 1000, 1L),
                    new Art(20L, "Painting B", "Desc B", 2000, 1L)
            ));
            setFieldUnchecked(controller, "selectedAuctionId", 1L);
            setFieldUnchecked(controller, "allAuctionSummaries", List.of(
                    summary(auctionA, null, null, 1000, Map.of()),
                    summary(auctionB, null, null, 2000, Map.of())
            ));

            invokeUnchecked(controller, "updateTableView", List.of(
                    summary(auctionB, null, null, 2000, Map.of()),
                    summary(auctionA, null, null, 1000, Map.of())
            ));

            assertSame(auctionA, getFieldUnchecked(controller, "selectedAuction"));
            assertEquals(1L, getFieldUnchecked(controller, "selectedAuctionId"));
            assertEquals(
                    "Painting A",
                    ((Label) getFieldUnchecked(controller, "detailProductName")).getText()
            );
        });
    }

    @Test
    void applyLocalFiltersClearsStaleDetailWhenSelectedAuctionIsFilteredOut() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            Auction auctionA = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50,
                    new Bid(1L, 1L, 5L, 1200, LocalDateTime.now()));
            Auction auctionB = auction(2L, 20L, AuctionStatus.OPEN, 2000, 50, null);
            MainApp.replaceCachedItems(List.of(
                    new Art(10L, "Painting A", "Desc A", 1000, 1L),
                    new Art(20L, "Painting B", "Desc B", 2000, 1L)
            ));
            setFieldUnchecked(controller, "allAuctionSummaries", List.of(
                    summary(auctionA, 5L, "Alice", 1200, Map.of(5L, "Alice")),
                    summary(auctionB, null, null, 2000, Map.of())
            ));
            setFieldUnchecked(controller, "selectedAuctionId", 1L);
            invokeUnchecked(controller, "updateTableView", List.of(
                    summary(auctionA, 5L, "Alice", 1200, Map.of(5L, "Alice")),
                    summary(auctionB, null, null, 2000, Map.of())
            ));
            ((TextField) getFieldUnchecked(controller, "searchField")).setText("Painting B");

            invokeUnchecked(controller, "applyLocalFilters");

            assertNull(getFieldUnchecked(controller, "selectedAuction"));
            assertNull(getFieldUnchecked(controller, "selectedAuctionId"));
            assertEquals("", ((Label) getFieldUnchecked(controller, "detailProductName")).getText());
            assertEquals("", ((Label) getFieldUnchecked(controller, "currentPriceDetailLabel")).getText());
            VBox bidHistoryContainer = (VBox) getFieldUnchecked(controller, "bidHistoryContainer");
            assertTrue(bidHistoryContainer.getChildren().isEmpty());
        });
    }

    @Test
    void applyLocalFiltersWithEmptyQueryKeepsEligibleSelection() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            Auction auctionA = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50,
                    new Bid(1L, 1L, 5L, 1200, LocalDateTime.now()));
            Auction auctionB = auction(2L, 20L, AuctionStatus.OPEN, 2000, 50, null);
            MainApp.replaceCachedItems(List.of(
                    new Art(10L, "Painting A", "Desc A", 1000, 1L),
                    new Art(20L, "Painting B", "Desc B", 2000, 1L)
            ));

            List<AuctionSummary> summaries = List.of(
                    summary(auctionA, 5L, "Alice", 1200, Map.of(5L, "Alice")),
                    summary(auctionB, null, null, 2000, Map.of())
            );
            setFieldUnchecked(controller, "allAuctionSummaries", summaries);
            setFieldUnchecked(controller, "selectedAuctionId", 1L);
            invokeUnchecked(controller, "updateTableView", summaries);
            ((TextField) getFieldUnchecked(controller, "searchField")).setText("  ");

            invokeUnchecked(controller, "applyLocalFilters");

            assertSame(auctionA, getFieldUnchecked(controller, "selectedAuction"));
            assertEquals(1L, getFieldUnchecked(controller, "selectedAuctionId"));
            assertEquals(
                    "Painting A",
                    ((Label) getFieldUnchecked(controller, "detailProductName")).getText()
            );
            assertEquals("1.200 VND", ((Label) getFieldUnchecked(controller, "currentPriceDetailLabel")).getText());
        });
    }

    @Test
    void switchingAuctionUpdatesDetailContextAndBidHistory() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            Auction auctionA = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50,
                    new Bid(1L, 1L, 5L, 1200, LocalDateTime.now()));
            Auction auctionB = auction(2L, 20L, AuctionStatus.OPEN, 2_000_000, 100_000,
                    new Bid(2L, 2L, 6L, 2_300_000, LocalDateTime.now()));
            MainApp.replaceCachedItems(List.of(
                    new Art(10L, "Painting A", "Desc A", 1000, 1L),
                    new Art(20L, "Painting B", "Desc B", 2000, 1L)
            ));
            setFieldUnchecked(controller, "allAuctionSummaries", List.of(
                    summary(auctionA, 5L, "Alice", 1200, Map.of(5L, "Alice")),
                    summary(auctionB, 6L, "Bob", 2_300_000, Map.of(6L, "Bob"))
            ));

            invokeUnchecked(controller, "updateDetailPanel", row(auctionA));
            invokeUnchecked(controller, "updateDetailPanel", row(auctionB));

            assertSame(auctionB, getFieldUnchecked(controller, "selectedAuction"));
            assertEquals(2L, getFieldUnchecked(controller, "selectedAuctionId"));
            assertEquals(
                    "Painting B",
                    ((Label) getFieldUnchecked(controller, "detailProductName")).getText()
            );
            assertEquals("2,3 triệu", ((Label) getFieldUnchecked(controller, "currentPriceDetailLabel")).getText());
            assertEquals("2 triệu", ((Label) getFieldUnchecked(controller, "startPriceLabel")).getText());
            assertEquals("100.000 VND", ((Label) getFieldUnchecked(controller, "minStepDetailLabel")).getText());
            VBox bidHistoryContainer = (VBox) getFieldUnchecked(controller, "bidHistoryContainer");
            assertEquals(1, bidHistoryContainer.getChildren().size());
            assertTrue(bidHistoryContainer.getChildren().get(0).getStyleClass().contains("top-bid-row"));
            HBox bidRow = (HBox) bidHistoryContainer.getChildren().get(0);
            HBox rightGroup = (HBox) bidRow.getChildren().get(2);
            Label amountLabel = (Label) rightGroup.getChildren().get(0);
            assertEquals("2,3 triệu", amountLabel.getText());
        });
    }

    @Test
    void placeBidSuccessClearsInputWithoutResettingSelectedAuction() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            Auction auction = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50, null);
            TextField bidAmountField = (TextField) getFieldUnchecked(controller, "bidAmountField");
            bidAmountField.setText("1500");
            setFieldUnchecked(controller, "selectedAuction", auction);
            setFieldUnchecked(controller, "selectedAuctionId", 1L);

            invokeUnchecked(controller, "handlePlaceBidResponse", new SuccessResponse("ok"));

            assertEquals("", bidAmountField.getText());
            assertSame(auction, getFieldUnchecked(controller, "selectedAuction"));
            assertEquals(1L, getFieldUnchecked(controller, "selectedAuctionId"));
        });
    }

    @Test
    void getOwnedCachedItemsReturnsOnlyCurrentSellerItems() throws Exception {
        DashboardController controller = new DashboardController();
        MainApp.setCurrentUser(new Bidder(5L, "alice", "pw", "a@a.com", "addr"));
        MainApp.replaceCachedItems(List.of(
                new Art(1L, "A", "d", 1000, 5L),
                new Art(2L, "B", "d", 1000, 9L),
                new Art(3L, "C", "d", 1000, 5L)
        ));

        @SuppressWarnings("unchecked")
        List<Item> ownedItems = (List<Item>) invoke(controller, "getOwnedCachedItems");

        assertEquals(2, ownedItems.size());
        assertTrue(ownedItems.stream().allMatch(item -> Long.valueOf(5L).equals(item.getOwnerId())));
    }

    @Test
    void handleLogoutResetsUserAndCachedItemsBeforeNavigationFails() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = new DashboardController();
            MainApp.setCurrentUser(new Bidder(5L, "alice", "pw", "a@a.com", "addr"));
            MainApp.cacheItem(new Art(1L, "Painting", "Oil", 1000, 9L));

            assertThrows(RuntimeException.class,
                    () -> invokeUnchecked(controller, "handleLogout", new Object[] {null}));

            assertNull(MainApp.getCurrentUser());
            assertTrue(MainApp.getCachedItems().isEmpty());
        });
    }

    @Test
    void applyLocalFiltersHonorsStatusFilter() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            javafx.scene.control.ComboBox<String> statusFilter = new javafx.scene.control.ComboBox<>();
            setFieldUnchecked(controller, "statusFilterComboBox", statusFilter);

            Auction openAuction = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50, null);
            Auction finishedAuction = auction(2L, 20L, AuctionStatus.FINISHED, 2000, 50, null);
            MainApp.replaceCachedItems(List.of(
                    new Art(10L, "Painting A", "Desc A", 1000, 1L),
                    new Art(20L, "Painting B", "Desc B", 2000, 1L)
            ));
            setFieldUnchecked(controller, "allAuctionSummaries", List.of(
                    summary(openAuction, null, null, 1000, Map.of()),
                    summary(finishedAuction, null, null, 2000, Map.of())
            ));

            statusFilter.setValue("FINISHED");
            invokeUnchecked(controller, "applyLocalFilters");

            TableView<?> auctionTable = (TableView<?>) getFieldUnchecked(controller, "auctionTable");
            assertEquals(1, auctionTable.getItems().size());
            DashboardController.AuctionRow row = (DashboardController.AuctionRow) auctionTable.getItems().get(0);
            assertSame(finishedAuction, row.getAuction());
        });
    }

    @Test
    void handleServerPushAcceptsBidUpdate() throws Exception {
        DashboardController controller = controllerWithDetailControls();

        runOnFxThread(() -> invokeUnchecked(
                controller,
                "handleServerPush",
                new BidUpdateResponse(7L, 5L, 1500.0)
        ));
        waitForFxQueue();
    }

    @Test
    void handleServerPushAcceptsCreatedAuctionUpdate() throws Exception {
        DashboardController controller = controllerWithDetailControls();

        runOnFxThread(() -> invokeUnchecked(
                controller,
                "handleServerPush",
                new AuctionUpdateResponse(7L, "CREATED")
        ));
        waitForFxQueue();
    }

    @Test
    void handleServerPushAcceptsUpdatedAuctionUpdate() throws Exception {
        DashboardController controller = controllerWithDetailControls();

        runOnFxThread(() -> invokeUnchecked(
                controller,
                "handleServerPush",
                new AuctionUpdateResponse(7L, "UPDATED")
        ));
        waitForFxQueue();
    }

    @Test
    void dashboardViewFxmlLoadsSuccessfully() throws Exception {
        runOnFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(
                    DashboardControllerTest.class.getResource("/com/auction/client/view/dashboard-view.fxml")
            );
            Parent root = loader.load();

            assertTrue(root instanceof javafx.scene.layout.AnchorPane);
            assertTrue(loader.getController() instanceof DashboardController);
        });
    }

    @Test
    void dashboardFxmlBindsAdminUserMenuLabelToManageUsersHandler() {
        String fxml = readResource("/com/auction/client/view/dashboard-view.fxml");
        Pattern pattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuAdminUsersLabel\"[^>]*onMouseClicked=\"#handleManageUsers\"[^>]*>",
                Pattern.DOTALL
        );

        assertTrue(pattern.matcher(fxml).find());
    }

    @Test
    void dashboardFxmlBindsSellerMenusToDedicatedMouseHandlers() {
        String fxml = readResource("/com/auction/client/view/dashboard-view.fxml");

        Pattern sellerItemsMenuPattern = Pattern.compile(
                "<HBox[^>]*fx:id=\"menuSellerItemsLabel\"[^>]*onMouseClicked=\"#handleSellerItemsMenuClick\"[^>]*>",
                Pattern.DOTALL
        );
        String sellerAuctionsMenuRegex = "<HBox[^>]*fx:id=\"menuSellerAuctionsLabel\""
                + "[^>]*onMouseClicked=\"#handleSellerAuctionsMenuClick\"[^>]*>";
        Pattern sellerAuctionsMenuPattern = Pattern.compile(sellerAuctionsMenuRegex, Pattern.DOTALL);

        assertTrue(sellerItemsMenuPattern.matcher(fxml).find());
        assertTrue(sellerAuctionsMenuPattern.matcher(fxml).find());
    }

    @Test
    void dashboardControllerDoesNotOverloadManageHandlersByEventType() {
        long manageItemsMethods = Arrays.stream(DashboardController.class.getDeclaredMethods())
                .filter(method -> "handleManageItems".equals(method.getName()))
                .count();
        long manageAuctionsMethods = Arrays.stream(DashboardController.class.getDeclaredMethods())
                .filter(method -> "handleManageAuctions".equals(method.getName()))
                .count();

        assertEquals(1, manageItemsMethods);
        assertEquals(1, manageAuctionsMethods);
    }

    @Test
    void dashboardFxmlDoesNotContainDuplicateSellerManageButtonsInSellerPanel() {
        String fxml = readResource("/com/auction/client/view/dashboard-view.fxml");

        String duplicateButtonsRegex = "<VBox[^>]*fx:id=\"sellerPanel\"[\\s\\S]*?"
                + "Quản lý sản phẩm đã tạo[\\s\\S]*?Quản lý Auction đã tạo[\\s\\S]*?</VBox>";
        Pattern duplicateButtonsPattern = Pattern.compile(duplicateButtonsRegex, Pattern.DOTALL);

        assertFalse(duplicateButtonsPattern.matcher(fxml).find());
    }

    @Test
    void currentPriceColumnUsesCompactTextAndFullAmountTooltip() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            TableColumn<DashboardController.AuctionRow, String> currentPriceColumn = new TableColumn<>();
            setFieldUnchecked(controller, "currentPriceColumn", currentPriceColumn);
            setFieldUnchecked(controller, "idColumn", new TableColumn<DashboardController.AuctionRow, String>());
            setFieldUnchecked(controller, "nameColumn", new TableColumn<DashboardController.AuctionRow, String>());
            setFieldUnchecked(controller, "leaderColumn", new TableColumn<DashboardController.AuctionRow, String>());
            setFieldUnchecked(controller, "minStepColumn", new TableColumn<DashboardController.AuctionRow, String>());
            setFieldUnchecked(controller, "timeColumn", new TableColumn<DashboardController.AuctionRow, String>());
            setFieldUnchecked(controller, "statusColumn", new TableColumn<DashboardController.AuctionRow, String>());
            setFieldUnchecked(controller, "statusFilterComboBox", new javafx.scene.control.ComboBox<String>());
            setFieldUnchecked(controller, "bidderPanel", new VBox());
            setFieldUnchecked(controller, "sellerPanel", new VBox());
            setFieldUnchecked(controller, "adminPanel", new VBox());

            invokeUnchecked(controller, "initialize");

            MainApp.replaceCachedItems(List.of(new Art(10L, "Painting A", "Desc A", 1000, 1L)));
            invokeUnchecked(controller, "updateTableView", List.of(
                    summary(auction(1L, 10L, AuctionStatus.OPEN, 1000, 50_000, null), null, null, 100_000_000, Map.of())
            ));

            @SuppressWarnings("unchecked")
            TableView<DashboardController.AuctionRow> table =
                    (TableView<DashboardController.AuctionRow>) getFieldUnchecked(controller, "auctionTable");
            DashboardController.AuctionRow row = table.getItems().get(0);
            assertEquals("100 triệu", row.currentPriceProperty().get());
            assertEquals("50.000 VND", row.minStepProperty().get());
            Tooltip tooltip = row.getCurrentPriceTooltip();
            assertEquals("100.000.000 VND", tooltip.getText());
            assertEquals(1000.0, tooltip.getShowDelay().toMillis());
            Tooltip minStepTooltip = row.getMinStepTooltip();
            assertEquals("50.000 VND", minStepTooltip.getText());
            assertEquals(1000.0, minStepTooltip.getShowDelay().toMillis());
        });
    }

    @Test
    void handleServerPushIgnoresRegularResponse() throws Exception {
        DashboardController controller = controllerWithDetailControls();

        runOnFxThread(() -> invokeUnchecked(controller, "handleServerPush", new SuccessResponse("ok")));
        waitForFxQueue();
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
            double currentAmount,
            Map<Long, String> bidderNamesById
    ) {
        return new AuctionSummary(auction, highestBidderId, highestBidderName, currentAmount, bidderNamesById);
    }

    private static Auction auction(
            Long auctionId,
            Long itemId,
            AuctionStatus status,
            double startingPrice,
            double minStep,
            Bid highestBid
    ) {
        Auction auction = new Auction(
                auctionId,
                itemId,
                startingPrice,
                minStep,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                status
        );
        if (highestBid != null) {
            try {
                Field highestBidField = Auction.class.getDeclaredField("highestBid");
                highestBidField.setAccessible(true);
                highestBidField.set(auction, highestBid);

                Field bidsField = Auction.class.getDeclaredField("bids");
                bidsField.setAccessible(true);
                @SuppressWarnings("unchecked")
                List<Bid> bids = (List<Bid>) bidsField.get(auction);
                bids.add(highestBid);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return auction;
    }

    private static void runOnFxThread(FxTask task) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                errorRef.set(t);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(5, TimeUnit.SECONDS)) {
            fail("Timed out waiting FX task");
        }
        Throwable error = errorRef.get();
        if (error != null) {
            if (error instanceof Exception exception) {
                throw exception;
            }
            if (error instanceof Error err) {
                throw err;
            }
            throw new RuntimeException(error);
        }
    }

    private static void waitForFxQueue() {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("Timed out waiting FX queue");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    @FunctionalInterface
    private interface FxTask {
        void run() throws Exception;
    }

    private static DashboardController controllerWithDetailControls() {
        DashboardController controller = new DashboardController();
        try {
            setField(controller, "auctionTable", new TableView<DashboardController.AuctionRow>());
            setField(controller, "searchField", new TextField());
            setField(controller, "detailProductName", new Label());
            setField(controller, "detailDescription", new Label());
            setField(controller, "startPriceLabel", new Label());
            setField(controller, "currentPriceDetailLabel", new Label());
            setField(controller, "minStepDetailLabel", new Label());
            setField(controller, "bidHistoryContainer", new VBox());
            setField(controller, "bidAmountField", new TextField());
            return controller;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static DashboardController.AuctionRow row(Auction auction) {
        return new DashboardController.AuctionRow(
                String.valueOf(auction.getId()),
                "Item",
                0,
                "--",
                "N/A",
                "N/A",
                auction
        );
    }

    private static Object invokeUnchecked(Object target, String methodName, Object... args) {
        try {
            return invoke(target, methodName, args);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void setFieldUnchecked(Object target, String fieldName, Object value) {
        try {
            setField(target, fieldName, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Object getFieldUnchecked(Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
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
}
