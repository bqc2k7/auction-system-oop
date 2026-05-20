package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.client.flow.dashboard.AutoBidOutbidUiAction;
import com.auction.client.flow.dashboard.AutoBidToggleUiAction;
import com.auction.client.flow.dashboard.DashboardAutoBidCoordinator;
import com.auction.client.flow.dashboard.DashboardRefreshAction;
import com.auction.client.flow.dashboard.DashboardRefreshCoordinator;
import com.auction.client.flow.dashboard.OutbidDialogServerResult;
import com.auction.model.Bidder;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.SuccessResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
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
    void getCurrentPriceReturnsHighestBidOrStartingPrice() throws Exception {
        DashboardController controller = new DashboardController();
        Auction withoutBid = auction(1L, 1L, AuctionStatus.OPEN, 1000, 50, null);
        Auction withBid = auction(2L, 2L, AuctionStatus.RUNNING, 1000, 50,
                new Bid(1L, 2L, 3L, 1500, LocalDateTime.now()));

        assertEquals(1000.0, (double) invoke(controller, "getCurrentPrice", withoutBid));
        assertEquals(1500.0, (double) invoke(controller, "getCurrentPrice", withBid));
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
            assertEquals("Painting A", ((Label) getFieldUnchecked(controller, "detailProductName")).getText());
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
            assertTrue(((ListView<?>) getFieldUnchecked(controller, "bidHistoryListView")).getItems().isEmpty());
        });
    }

    @Test
    void switchingAuctionUpdatesDetailContextAndBidHistory() throws Exception {
        runOnFxThread(() -> {
            DashboardController controller = controllerWithDetailControls();
            Auction auctionA = auction(1L, 10L, AuctionStatus.OPEN, 1000, 50,
                    new Bid(1L, 1L, 5L, 1200, LocalDateTime.now()));
            Auction auctionB = auction(2L, 20L, AuctionStatus.OPEN, 2000, 50,
                    new Bid(2L, 2L, 6L, 2300, LocalDateTime.now()));
            MainApp.replaceCachedItems(List.of(
                    new Art(10L, "Painting A", "Desc A", 1000, 1L),
                    new Art(20L, "Painting B", "Desc B", 2000, 1L)
            ));
            setFieldUnchecked(controller, "allAuctionSummaries", List.of(
                    summary(auctionA, 5L, "Alice", 1200, Map.of(5L, "Alice")),
                    summary(auctionB, 6L, "Bob", 2300, Map.of(6L, "Bob"))
            ));

            invokeUnchecked(controller, "updateDetailPanel", row(auctionA));
            invokeUnchecked(controller, "updateDetailPanel", row(auctionB));

            assertSame(auctionB, getFieldUnchecked(controller, "selectedAuction"));
            assertEquals(2L, getFieldUnchecked(controller, "selectedAuctionId"));
            assertEquals("Painting B", ((Label) getFieldUnchecked(controller, "detailProductName")).getText());
            assertEquals("2.300 VND", ((Label) getFieldUnchecked(controller, "currentPriceDetailLabel")).getText());
            assertEquals(List.of("Bob - 2.300 VND"),
                    ((ListView<String>) getFieldUnchecked(controller, "bidHistoryListView")).getItems());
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
    void autoBidToggleCoordinatorKeepsImmediateOutbidAsRemoveAndSync() {
        DashboardAutoBidCoordinator coordinator = new DashboardAutoBidCoordinator();

        AutoBidToggleUiAction action = coordinator.mapToggleResponse(
                false,
                10L,
                2500,
                new SuccessResponse("OUTBID_IMMEDIATELY")
        );

        assertTrue(action.shouldRemoveLocalMax());
        assertTrue(action.shouldSyncUi());
        assertFalse(action.shouldPutLocalMax());
    }

    @Test
    void outbidCoordinatorKeepsUnselectedAuctionAsNoDialogNoSync() {
        DashboardAutoBidCoordinator coordinator = new DashboardAutoBidCoordinator();

        AutoBidOutbidUiAction action = coordinator.mapOutbidDecision(10L, false, "N/A", 0);

        assertTrue(action.shouldRemoveLocalMax());
        assertFalse(action.shouldOpenDialog());
        assertFalse(action.shouldSyncUi());
    }

    @Test
    void retryCoordinatorKeepsErrorAsShowErrorAndReopen() {
        DashboardAutoBidCoordinator coordinator = new DashboardAutoBidCoordinator();

        AutoBidOutbidUiAction action = coordinator.mapRetryServerResult(
                10L,
                OutbidDialogServerResult.error("Bật Auto-bid thất bại: boom")
        );

        assertTrue(action.shouldShowError());
        assertTrue(action.shouldReopenDialog());
    }

    @Test
    void handleServerPushKeepsCreatedAndDeletedAsItemsThenAuctionsPath() {
        DashboardRefreshCoordinator coordinator = new DashboardRefreshCoordinator();

        DashboardRefreshAction created = coordinator.decide(new AuctionUpdateResponse(10L, "CREATED"));
        DashboardRefreshAction deleted = coordinator.decide(new AuctionUpdateResponse(10L, "DELETED"));

        assertTrue(created.reloadItemsFirst());
        assertTrue(created.reloadAuctions());
        assertTrue(deleted.reloadItemsFirst());
        assertTrue(deleted.reloadAuctions());
    }

    @Test
    void handleServerPushKeepsStatusAndUpdatedAsAuctionsOnlyPath() {
        DashboardRefreshCoordinator coordinator = new DashboardRefreshCoordinator();

        DashboardRefreshAction statusChanged = coordinator.decide(new AuctionUpdateResponse(10L, "STATUS_CHANGED"));
        DashboardRefreshAction updated = coordinator.decide(new AuctionUpdateResponse(10L, "UPDATED"));

        assertFalse(statusChanged.reloadItemsFirst());
        assertTrue(statusChanged.reloadAuctions());
        assertFalse(updated.reloadItemsFirst());
        assertTrue(updated.reloadAuctions());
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
            setField(controller, "bidHistoryListView", new ListView<String>());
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
                "0 VND",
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
