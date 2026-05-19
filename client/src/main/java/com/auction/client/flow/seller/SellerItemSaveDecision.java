package com.auction.client.flow.seller;

import com.auction.network.dto.UpdateItemRequest;

public record SellerItemSaveDecision(
        boolean shouldSendRequest,
        String errorMessage,
        UpdateItemRequest request
) {
    public static SellerItemSaveDecision invalid(String errorMessage) {
        return new SellerItemSaveDecision(false, errorMessage, null);
    }

    public static SellerItemSaveDecision valid(UpdateItemRequest request) {
        return new SellerItemSaveDecision(true, null, request);
    }
}
