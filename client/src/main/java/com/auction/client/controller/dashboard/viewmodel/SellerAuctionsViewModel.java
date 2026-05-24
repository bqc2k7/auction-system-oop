package com.auction.client.controller.dashboard.viewmodel;

import com.auction.network.dto.AuctionSummary;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record SellerAuctionsViewModel(
        List<AuctionSummary> auctionSummaries,
        Set<Long> sellerItemIds,
        Map<Long, String> auctionDisplayIds
) {
}
