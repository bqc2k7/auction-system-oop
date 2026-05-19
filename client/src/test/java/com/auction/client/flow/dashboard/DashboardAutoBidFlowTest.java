package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DashboardAutoBidFlowTest {

    @Test
    void prefersServerMaxAmountWhenProvided() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidOutbidDecision decision = flow.decideOutbidHandling(
                10L,
                1200,
                1300,
                2000,
                Map.of(10L, 1500.0),
                selectedAuction
        );

        assertEquals("2000.0", decision.maxAmountDisplay());
        assertTrue(decision.shouldSyncAutoBidUi());
        assertTrue(decision.shouldShowOutbidDialog());
        assertEquals(1300.0, decision.nextBid());
    }

    @Test
    void fallsBackToLocalMaxAmountWhenServerMaxMissing() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidOutbidDecision decision = flow.decideOutbidHandling(
                10L,
                1200,
                1300,
                0,
                Map.of(10L, 1750.0),
                selectedAuction
        );

        assertEquals("1750.0", decision.maxAmountDisplay());
        assertTrue(decision.shouldShowOutbidDialog());
    }

    @Test
    void calculatesNextBidFromCurrentPriceWhenServerNextBidMissing() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidOutbidDecision decision = flow.decideOutbidHandling(
                10L,
                1200,
                0,
                0,
                Map.of(),
                selectedAuction
        );

        assertEquals(3200.0, decision.nextBid());
        assertEquals("N/A", decision.maxAmountDisplay());
    }

    @Test
    void skipsDialogWhenOutbidAuctionIsNotSelected() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(99L, 50);

        AutoBidOutbidDecision decision = flow.decideOutbidHandling(
                10L,
                1200,
                1300,
                0,
                Map.of(),
                selectedAuction
        );

        assertFalse(decision.shouldSyncAutoBidUi());
        assertFalse(decision.shouldShowOutbidDialog());
    }

    @Test
    void invalidRetryInputRequestsErrorAndDialogReopen() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();

        AutoBidRetryDecision decision = flow.handleOutbidDialogInput("   ", 10L, 1300);

        assertEquals("Giá nhập vào không hợp lệ, vui lòng thử lại.", decision.errorMessage());
        assertTrue(decision.shouldReopenDialog());
        assertFalse(decision.shouldSendRequest());
    }

    @Test
    void validRetryInputBuildsSetAutoBidRequest() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();

        AutoBidRetryDecision decision = flow.handleOutbidDialogInput(" 2500 ", 10L, 1300);

        assertTrue(decision.shouldSendRequest());
        assertFalse(decision.shouldReopenDialog());
        assertEquals(2500.0, decision.submittedMaxAmount());
        assertEquals(10L, decision.request().getAuctionId());
        assertEquals(2500.0, decision.request().getMaxAmount());
    }

    @Test
    void retrySuccessUpdatesLocalStateWithoutReopen() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();

        AutoBidRetryServerResult result = flow.handleRetryResponse(new SuccessResponse("ok"), 10L, 2500);

        assertTrue(result.shouldSyncAutoBidUi());
        assertFalse(result.shouldReopenDialog());
        assertEquals(2500.0, result.updatedLocalMaxAmount());
        assertNull(result.errorMessage());
    }

    @Test
    void retryErrorShowsMessageAndReopensDialog() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();

        AutoBidRetryServerResult result = flow.handleRetryResponse(new ErrorResponse("boom"), 10L, 2500);

        assertFalse(result.shouldSyncAutoBidUi());
        assertTrue(result.shouldReopenDialog());
        assertEquals("Bật Auto-bid thất bại: boom", result.errorMessage());
    }

    @Test
    void rejectsAutoBidToggleWhenNoAuctionSelected() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();

        AutoBidToggleDecision decision = flow.validateToggleInput(null, "2500", Map.of());

        assertFalse(decision.shouldSendRequest());
        assertFalse(decision.shouldAskConfirmation());
        assertEquals("Vui lòng chọn một phiên đấu giá!", decision.errorMessage());
    }

    @Test
    void rejectsAutoBidToggleWhenSelectedAuctionIdIsMissing() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(null, 50);

        AutoBidToggleDecision decision = flow.validateToggleInput(selectedAuction, "2500", Map.of());

        assertFalse(decision.shouldSendRequest());
        assertFalse(decision.shouldAskConfirmation());
        assertEquals("Vui lòng chọn một phiên đấu giá hợp lệ!", decision.errorMessage());
    }

    @Test
    void rejectsToggleOnWhenMaxPriceBlank() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidToggleDecision decision = flow.validateToggleInput(selectedAuction, "   ", Map.of());

        assertFalse(decision.shouldSendRequest());
        assertFalse(decision.shouldAskConfirmation());
        assertEquals("Vui lòng nhập một số hợp lệ cho giá tối đa.", decision.errorMessage());
    }

    @Test
    void rejectsToggleOnWhenMaxPriceNotNumber() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidToggleDecision decision = flow.validateToggleInput(selectedAuction, "abc", Map.of());

        assertFalse(decision.shouldSendRequest());
        assertFalse(decision.shouldAskConfirmation());
        assertEquals("Vui lòng nhập một số hợp lệ cho giá tối đa.", decision.errorMessage());
    }

    @Test
    void rejectsToggleOnWhenMaxPriceNotPositive() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidToggleDecision decision = flow.validateToggleInput(selectedAuction, "0", Map.of());

        assertFalse(decision.shouldSendRequest());
        assertFalse(decision.shouldAskConfirmation());
        assertEquals("Vui lòng nhập một số hợp lệ cho giá tối đa.", decision.errorMessage());
    }

    @Test
    void validToggleOnBuildsSetAutoBidRequestAndAsksConfirmation() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidToggleDecision decision = flow.validateToggleInput(selectedAuction, " 2500 ", Map.of());

        assertTrue(decision.shouldSendRequest());
        assertTrue(decision.shouldAskConfirmation());
        assertFalse(decision.toggleOff());
        assertNull(decision.errorMessage());
        assertEquals(2500.0, decision.submittedMaxAmount());
        assertEquals(10L, decision.request().getAuctionId());
        assertEquals(2500.0, decision.request().getMaxAmount());
    }

    @Test
    void toggleOffBuildsDisableRequestAndAsksConfirmation() {
        DashboardAutoBidFlow flow = new DashboardAutoBidFlow();
        Auction selectedAuction = runningAuction(10L, 50);

        AutoBidToggleDecision decision = flow.validateToggleInput(selectedAuction, "ignored", Map.of(10L, 3000.0));

        assertTrue(decision.shouldSendRequest());
        assertTrue(decision.shouldAskConfirmation());
        assertTrue(decision.toggleOff());
        assertNull(decision.errorMessage());
        assertEquals(0.0, decision.submittedMaxAmount());
        assertEquals(10L, decision.request().getAuctionId());
        assertEquals(0.0, decision.request().getMaxAmount());
    }

    private static Auction runningAuction(Long auctionId, double minStep) {
        return new Auction(
                auctionId,
                100L,
                1000,
                minStep,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
    }
}
