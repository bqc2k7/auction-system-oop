package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import org.junit.jupiter.api.Test;

class DashboardAutoBidCoordinatorTest {

    private static final long AUCTION_ID = 10L;
    private static final double MAX_AMOUNT = 2500.0;
    private static final String CURRENT_MAX_DISPLAY = "1750.0";
    private static final double NEXT_BID = 1300.0;

    private final DashboardAutoBidCoordinator coordinator = new DashboardAutoBidCoordinator();

    @Test
    void toggleOffSuccessRemovesLocalStateAndSyncsUi() {
        AutoBidToggleUiAction action = coordinator.mapToggleResponse(
                true,
                AUCTION_ID,
                MAX_AMOUNT,
                new SuccessResponse("ok")
        );

        assertTrue(action.shouldRemoveLocalMax());
        assertTrue(action.shouldSyncUi());
        assertFalse(action.shouldShowError());
    }

    @Test
    void toggleOnImmediateOutbidRemovesLocalStateAndSyncsUi() {
        AutoBidToggleUiAction action = coordinator.mapToggleResponse(
                false,
                AUCTION_ID,
                MAX_AMOUNT,
                new SuccessResponse("OUTBID_IMMEDIATELY")
        );

        assertTrue(action.shouldRemoveLocalMax());
        assertFalse(action.shouldPutLocalMax());
        assertTrue(action.shouldSyncUi());
    }

    @Test
    void toggleOnNormalSuccessStoresLocalStateAndSyncsUi() {
        AutoBidToggleUiAction action = coordinator.mapToggleResponse(
                false,
                AUCTION_ID,
                MAX_AMOUNT,
                new SuccessResponse("ok")
        );

        assertTrue(action.shouldPutLocalMax());
        assertEquals(MAX_AMOUNT, action.updatedLocalMaxAmount());
        assertTrue(action.shouldSyncUi());
    }

    @Test
    void toggleResponseErrorShowsMappedMessageWithoutSync() {
        AutoBidToggleUiAction action = coordinator.mapToggleResponse(
                false,
                AUCTION_ID,
                MAX_AMOUNT,
                new ErrorResponse("boom")
        );

        assertTrue(action.shouldShowError());
        assertTrue(action.errorMessage().contains("boom"));
        assertTrue(action.errorMessage().contains("Auto-bid"));
        assertFalse(action.shouldSyncUi());
    }

    @Test
    void outbidForUnselectedAuctionRemovesLocalStateWithoutUiSyncOrDialog() {
        AutoBidOutbidUiAction action = coordinator.mapOutbidDecision(
                AUCTION_ID,
                false,
                CURRENT_MAX_DISPLAY,
                NEXT_BID
        );

        assertTrue(action.shouldRemoveLocalMax());
        assertFalse(action.shouldSyncUi());
        assertFalse(action.shouldOpenDialog());
    }

    @Test
    void outbidForSelectedAuctionSyncsUiAndOpensDialog() {
        AutoBidOutbidUiAction action = coordinator.mapOutbidDecision(
                AUCTION_ID,
                true,
                CURRENT_MAX_DISPLAY,
                NEXT_BID
        );

        assertTrue(action.shouldRemoveLocalMax());
        assertTrue(action.shouldSyncUi());
        assertTrue(action.shouldOpenDialog());
        assertEquals(NEXT_BID, action.nextBid());
        assertEquals(CURRENT_MAX_DISPLAY, action.maxAmountDisplay());
    }

    @Test
    void retrySuccessPutsLocalStateAndDoesNotReopenDialog() {
        AutoBidOutbidUiAction action = coordinator.mapRetryServerResult(
                AUCTION_ID,
                OutbidDialogServerResult.success(3000)
        );

        assertTrue(action.shouldPutLocalMax());
        assertEquals(3000, action.updatedLocalMaxAmount());
        assertFalse(action.shouldReopenDialog());
        assertFalse(action.shouldShowError());
    }

    @Test
    void retryErrorReopensDialogAndShowsError() {
        AutoBidOutbidUiAction action = coordinator.mapRetryServerResult(
                AUCTION_ID,
                OutbidDialogServerResult.error("Bật Auto-bid thất bại: boom")
        );

        assertTrue(action.shouldShowError());
        assertTrue(action.errorMessage().contains("boom"));
        assertTrue(action.errorMessage().contains("Auto-bid"));
        assertTrue(action.shouldReopenDialog());
    }
}
