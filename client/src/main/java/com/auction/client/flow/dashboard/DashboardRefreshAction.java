package com.auction.client.flow.dashboard;

public record DashboardRefreshAction(
        boolean reloadAuctions,
        boolean reloadItemsFirst,
        boolean showNotification,
        String notificationTitle,
        String notificationMessage,
        boolean forceLogout
) {
    public static DashboardRefreshAction none() {
        return new DashboardRefreshAction(false, false, false, null, null, false);
    }

    public static DashboardRefreshAction reloadAuctionsOnly() {
        return new DashboardRefreshAction(true, false, false, null, null, false);
    }

    public static DashboardRefreshAction reloadItemsThenAuctions() {
        return new DashboardRefreshAction(true, true, false, null, null, false);
    }

    public static DashboardRefreshAction showNotification(String title, String message, boolean forceLogout) {
        return new DashboardRefreshAction(false, false, true, title, message, forceLogout);
    }
}
