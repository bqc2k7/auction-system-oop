package com.auction.client.flow.dashboard;

import com.auction.network.dto.AuctionUpdateResponse;
import com.auction.network.dto.BidUpdateResponse;
import com.auction.network.dto.NotificationResponse;

public class DashboardRefreshCoordinator {

    public DashboardRefreshAction decide(Object response) {
        if (response instanceof BidUpdateResponse) {
            return DashboardRefreshAction.reloadAuctionsOnly();
        }

        if (response instanceof AuctionUpdateResponse auctionUpdate) {
            String eventType = auctionUpdate.eventType();
            if ("CREATED".equals(eventType) || "DELETED".equals(eventType)) {
                return DashboardRefreshAction.reloadItemsThenAuctions();
            }
            return DashboardRefreshAction.reloadAuctionsOnly();
        }

        if (response instanceof NotificationResponse notification) {
            return DashboardRefreshAction.showNotification(
                    notification.title(),
                    notification.message(),
                    notification.forceLogout()
            );
        }

        return DashboardRefreshAction.none();
    }
}
