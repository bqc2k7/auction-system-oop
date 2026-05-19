package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import org.junit.jupiter.api.Test;

class DashboardOutbidDialogFlowTest {

    @Test
    void invalidInputRequestsErrorAndDialogReopen() {
        DashboardOutbidDialogFlow flow = new DashboardOutbidDialogFlow();

        OutbidDialogSubmissionResult result = flow.handleSubmission("   ", 10L);

        assertEquals("Giá nhập vào không hợp lệ, vui lòng thử lại.", result.errorMessage());
        assertTrue(result.shouldReopenDialog());
        assertFalse(result.shouldSendRequest());
    }

    @Test
    void validInputBuildsSetAutoBidRequest() {
        DashboardOutbidDialogFlow flow = new DashboardOutbidDialogFlow();

        OutbidDialogSubmissionResult result = flow.handleSubmission(" 2500 ", 10L);

        assertTrue(result.shouldSendRequest());
        assertFalse(result.shouldReopenDialog());
        assertEquals(2500.0, result.submittedMaxAmount());
        assertEquals(10L, result.request().getAuctionId());
        assertEquals(2500.0, result.request().getMaxAmount());
    }

    @Test
    void successResponseUpdatesLocalStateWithoutReopen() {
        DashboardOutbidDialogFlow flow = new DashboardOutbidDialogFlow();

        OutbidDialogServerResult result = flow.handleServerResponse(new SuccessResponse("ok"), 2500);

        assertTrue(result.shouldSyncAutoBidUi());
        assertFalse(result.shouldReopenDialog());
        assertEquals(2500.0, result.updatedLocalMaxAmount());
        assertNull(result.errorMessage());
    }

    @Test
    void errorResponseShowsMessageAndReopensDialog() {
        DashboardOutbidDialogFlow flow = new DashboardOutbidDialogFlow();

        OutbidDialogServerResult result = flow.handleServerResponse(new ErrorResponse("boom"));

        assertFalse(result.shouldSyncAutoBidUi());
        assertTrue(result.shouldReopenDialog());
        assertEquals("Bật Auto-bid thất bại: boom", result.errorMessage());
    }
}
