package com.auction.client.flow.dashboard;

public record PlaceBidActionResult(boolean clearInput, String errorMessage) {

    public static PlaceBidActionResult success() {
        return new PlaceBidActionResult(true, null);
    }

    public static PlaceBidActionResult error(String errorMessage) {
        return new PlaceBidActionResult(false, errorMessage);
    }
}
