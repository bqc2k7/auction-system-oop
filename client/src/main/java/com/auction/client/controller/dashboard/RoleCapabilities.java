package com.auction.client.controller.dashboard;

public record RoleCapabilities(
        boolean canDeleteAuction,
        boolean canCreateItem,
        boolean canCreateAuction,
        boolean canPlaceBid,
        boolean canViewBidderHistory
) {
    public static RoleCapabilities fromRole(String role) {
        String normalized = role == null ? "" : role.toUpperCase();
        return switch (normalized) {
            case "ADMIN" -> new RoleCapabilities(true, false, false, false, false);
            case "SELLER" -> new RoleCapabilities(false, true, true, false, false);
            case "BIDDER" -> new RoleCapabilities(false, false, false, true, true);
            default -> new RoleCapabilities(false, false, false, false, false);
        };
    }
}
