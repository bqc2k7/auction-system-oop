package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.NotificationResponse;
import org.junit.jupiter.api.Test;

class DashboardRefreshCoordinatorTest {

    private final DashboardRefreshCoordinator coordinator = new DashboardRefreshCoordinator();

    @Test
    void bidUpdateTriggersAuctionReloadOnly() {
        DashboardRefreshAction action = coordinator.decide(new BidUpdateResponse(10L, 20L, 1500.0));

        assertTrue(action.reloadAuctions());
        assertFalse(action.reloadItemsFirst());
        assertFalse(action.showNotification());
        assertFalse(action.forceLogout());
    }

    @Test
    void createdAuctionTriggersItemsThenAuctionsReload() {
        DashboardRefreshAction action = coordinator.decide(new AuctionUpdateResponse(10L, "CREATED"));

        assertTrue(action.reloadAuctions());
        assertTrue(action.reloadItemsFirst());
        assertFalse(action.showNotification());
    }

    @Test
    void deletedAuctionTriggersItemsThenAuctionsReload() {
        DashboardRefreshAction action = coordinator.decide(new AuctionUpdateResponse(10L, "DELETED"));

        assertTrue(action.reloadAuctions());
        assertTrue(action.reloadItemsFirst());
        assertFalse(action.showNotification());
    }

    @Test
    void statusChangedAuctionTriggersAuctionReloadOnly() {
        DashboardRefreshAction action = coordinator.decide(new AuctionUpdateResponse(10L, "STATUS_CHANGED"));

        assertTrue(action.reloadAuctions());
        assertFalse(action.reloadItemsFirst());
        assertFalse(action.showNotification());
    }

    @Test
    void updatedAuctionTriggersAuctionReloadOnly() {
        DashboardRefreshAction action = coordinator.decide(new AuctionUpdateResponse(10L, "UPDATED"));

        assertTrue(action.reloadAuctions());
        assertFalse(action.reloadItemsFirst());
        assertFalse(action.showNotification());
    }

    @Test
    void notificationKeepsMessageAndForceLogoutFlag() {
        NotificationResponse response = new NotificationResponse("Warn", "Body", true);

        DashboardRefreshAction action = coordinator.decide(response);

        assertFalse(action.reloadAuctions());
        assertFalse(action.reloadItemsFirst());
        assertTrue(action.showNotification());
        assertEquals("Warn", action.notificationTitle());
        assertEquals("Body", action.notificationMessage());
        assertTrue(action.forceLogout());
    }

    @Test
    void unsupportedResponseReturnsNoAction() {
        DashboardRefreshAction action = coordinator.decide("unexpected");

        assertFalse(action.reloadAuctions());
        assertFalse(action.reloadItemsFirst());
        assertFalse(action.showNotification());
        assertFalse(action.forceLogout());
    }
}
