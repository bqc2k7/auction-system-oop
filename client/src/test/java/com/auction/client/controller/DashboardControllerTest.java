package com.auction.client.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MainApp;
import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DashboardControllerTest {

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
                Field field = Auction.class.getDeclaredField("highestBid");
                field.setAccessible(true);
                field.set(auction, highestBid);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return auction;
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
