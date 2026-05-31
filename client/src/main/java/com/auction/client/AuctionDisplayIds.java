package com.auction.client;

import com.auction.model.Auction;
import com.auction.network.dto.AuctionSummary;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps server auction IDs to sequential display IDs (1, 2, 3, ...) used in the UI.
 */
public final class AuctionDisplayIds {

    private AuctionDisplayIds() {
    }

    public static Map<Long, String> buildFromSummaries(Collection<AuctionSummary> auctionSummaries) {
        Map<Long, String> displayIds = new HashMap<>();
        if (auctionSummaries == null || auctionSummaries.isEmpty()) {
            return displayIds;
        }

        List<Auction> sortedAuctions = auctionSummaries.stream()
                .map(AuctionSummary::auction)
                .filter(auction -> auction != null && auction.getId() != null)
                .sorted(Comparator.comparing(Auction::getId))
                .toList();

        for (int index = 0; index < sortedAuctions.size(); index++) {
            displayIds.put(sortedAuctions.get(index).getId(), String.valueOf(index + 1));
        }
        return displayIds;
    }

    public static String resolve(Map<Long, String> displayIds, Long auctionId) {
        if (auctionId == null) {
            return "N/A";
        }
        if (displayIds == null) {
            return "N/A";
        }
        return displayIds.getOrDefault(auctionId, "N/A");
    }
}
