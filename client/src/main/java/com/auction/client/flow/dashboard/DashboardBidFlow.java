package com.auction.client.flow.dashboard;

import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;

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

    private double calculateMinimumBid(Auction auction) {
        Bid highestBid = auction.getHighestBid();
        if (highestBid == null) {
            return auction.getStartingPrice();
        }
        return highestBid.getAmount() + auction.getMinStep();
    }
}
