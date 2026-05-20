package com.auction.client.flow.dashboard;

import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;

public class DashboardAutoBidCoordinator {

    public AutoBidToggleUiAction mapToggleResponse(
            boolean toggleOff,
            Long auctionId,
            double submittedMaxAmount,
            Object response
    ) {
        if (response instanceof SuccessResponse success) {
            if (toggleOff || "OUTBID_IMMEDIATELY".equals(success.message())) {
                return AutoBidToggleUiAction.removeAndSync();
            }
            return AutoBidToggleUiAction.putAndSync(submittedMaxAmount);
        }
        if (response instanceof ErrorResponse error) {
            return AutoBidToggleUiAction.error(buildToggleErrorMessage(toggleOff, error.message()));
        }
        return AutoBidToggleUiAction.error(buildToggleErrorMessage(toggleOff, null));
    }

    public AutoBidOutbidUiAction mapOutbidDecision(
            Long outbidAuctionId,
            boolean shouldShowDialog,
            String maxAmountDisplay,
            double nextBid
    ) {
        if (!shouldShowDialog) {
            return AutoBidOutbidUiAction.removeOnly();
        }
        return AutoBidOutbidUiAction.removeSyncAndOpen(nextBid, maxAmountDisplay);
    }

    public AutoBidOutbidUiAction mapRetryServerResult(Long auctionId, OutbidDialogServerResult serverResult) {
        if (serverResult.shouldSyncAutoBidUi() && serverResult.updatedLocalMaxAmount() != null) {
            return AutoBidOutbidUiAction.retrySuccess(serverResult.updatedLocalMaxAmount());
        }
        return AutoBidOutbidUiAction.retryError(serverResult.errorMessage());
    }

    private String buildToggleErrorMessage(boolean toggleOff, String detail) {
        String prefix = toggleOff ? "Tắt" : "Bật";
        if (detail == null || detail.isBlank()) {
            return prefix + " Auto-bid thất bại.";
        }
        return prefix + " Auto-bid thất bại: " + detail;
    }
}
