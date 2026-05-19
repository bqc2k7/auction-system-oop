package com.auction.client.flow.dashboard;

import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardBidFlow {

    public BidValidationResult validateBidInput(Auction auction, String rawAmount) {
        if (auction == null) {
            return BidValidationResult.failure("Vui lòng chọn phiên đấu giá!");
        }

        if (rawAmount == null || rawAmount.trim().isEmpty()) {
            return BidValidationResult.failure("Vui lòng nhập số tiền!");
        }

        double amount;
        try {
            amount = Double.parseDouble(rawAmount.trim());
        } catch (NumberFormatException e) {
            return BidValidationResult.failure("Gía không hợp lệ!");
        }

        if (amount <= 0) {
            return BidValidationResult.failure("Gia dat phai lon hon 0!");
        }

        double minimumBid = calculateMinimumBid(auction);
        if (amount < minimumBid) {
            return BidValidationResult.failure("Gia dat toi thieu la " + MoneyFormatter.formatVnd(minimumBid) + "!");
        }

        return BidValidationResult.success(amount);
    }

    public PlaceBidActionResult mapPlaceBidResponse(Object response) {
        if (response instanceof SuccessResponse) {
            return PlaceBidActionResult.success();
        }
        if (response instanceof ErrorResponse error) {
            return PlaceBidActionResult.error("Đặt giá thất bại: " + error.message());
        }
        return PlaceBidActionResult.error("Phản hồi đặt giá không hợp lệ!");
    }

    public List<AuctionSummary> filterAuctionSummaries(
            List<AuctionSummary> allAuctionSummaries,
            String statusFilter,
            String searchQuery,
            Map<Long, String> auctionDisplayIds,
            Map<Long, String> itemNamesByItemId
    ) {
        if (allAuctionSummaries == null) {
            return List.of();
        }

        String normalizedStatus = statusFilter == null ? "ALL" : statusFilter.trim();
        String normalizedQuery = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);

        return allAuctionSummaries.stream()
                .filter(summary -> summary != null && summary.auction() != null)
                .filter(summary -> "ALL".equalsIgnoreCase(normalizedStatus)
                        || summary.auction().getStatus().toString().equalsIgnoreCase(normalizedStatus))
                .filter(summary -> matchesSearch(
                        summary.auction(),
                        normalizedQuery,
                        auctionDisplayIds,
                        itemNamesByItemId
                ))
                .toList();
    }

    private boolean matchesSearch(
            Auction auction,
            String normalizedQuery,
            Map<Long, String> auctionDisplayIds,
            Map<Long, String> itemNamesByItemId
    ) {
        if (normalizedQuery == null || normalizedQuery.isEmpty()) {
            return true;
        }

        String itemName = "";
        if (itemNamesByItemId != null && auction.getItemId() != null) {
            String mappedItemName = itemNamesByItemId.get(auction.getItemId());
            if (mappedItemName != null) {
                itemName = mappedItemName.toLowerCase(Locale.ROOT);
            }
        }

        String auctionDisplayId = "";
        if (auctionDisplayIds != null && auction.getId() != null) {
            String mappedDisplayId = auctionDisplayIds.get(auction.getId());
            if (mappedDisplayId != null) {
                auctionDisplayId = mappedDisplayId.toLowerCase(Locale.ROOT);
            }
        }

        String itemId = auction.getItemId() == null ? "" : auction.getItemId().toString();
        return itemName.contains(normalizedQuery)
                || auctionDisplayId.contains(normalizedQuery)
                || itemId.contains(normalizedQuery);
    }

    private double calculateMinimumBid(Auction auction) {
        Bid highestBid = auction.getHighestBid();
        if (highestBid == null) {
            return auction.getStartingPrice();
        }
        return highestBid.getAmount() + auction.getMinStep();
    }
}
