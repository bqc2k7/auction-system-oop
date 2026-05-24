package com.auction.client.controller.dashboard;

public interface DashboardCallbacks {
    void onSearchChanged(String query, String status);

    void onRefreshRequested();

    void onAuctionRowClicked(Long auctionId);

    void onDeleteAuctionRequested(Long auctionId);

    void onCreateItemRequested();

    default void onEditItemRequested(Long itemId) {
    }

    void onCreateAuctionRequested();

    default void onEditAuctionRequested(Long auctionId) {
    }

    void onPlaceBidRequested(Long auctionId, double amount);

    void onToggleAutoBidRequested(Long auctionId, Double maxAmountOrNull);

    void onBackRequested();
}
