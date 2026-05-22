package com.auction.client.controller.dashboard;

public interface DashboardCallbacks {
    void onSearchChanged(String query, String status);

    void onRefreshRequested();

    void onAuctionRowClicked(Long auctionId);

    void onDeleteAuctionRequested(Long auctionId);

    void onCreateItemRequested();

    void onCreateAuctionRequested();

    void onPlaceBidRequested(Long auctionId, double amount);

    void onToggleAutoBidRequested(Long auctionId, Double maxAmountOrNull);

    void onBackRequested();
}
