package com.auction.client.controller.dashboard.viewmodel;

import java.util.List;

public record AuctionListViewModel(
        List<AuctionRowViewModel> rows,
        String searchQuery,
        String statusFilter,
        Long selectedAuctionId,
        boolean showDeleteAction
) {
}
