package com.auction.client.flow.seller;

import com.auction.network.dto.UpdateAuctionRequest;

public record SellerAuctionSaveDecision(
        boolean shouldSendRequest,
        String errorMessage,
        UpdateAuctionRequest request
) {
    public static SellerAuctionSaveDecision invalid(String errorMessage) {
        return new SellerAuctionSaveDecision(false, errorMessage, null);
    }

    public static SellerAuctionSaveDecision valid(UpdateAuctionRequest request) {
        return new SellerAuctionSaveDecision(true, null, request);
    }
}
