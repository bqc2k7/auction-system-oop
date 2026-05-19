package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DashboardBidFlowTest {

    @Test
    void rejectsBidBelowCurrentPricePlusMinimumStep() {
        DashboardBidFlow flow = new DashboardBidFlow();
        Auction auction = auctionWithHighestBid(1200, 50);

        BidValidationResult result = flow.validateBidInput(auction, "1249");

        assertFalse(result.ok());
        assertEquals("Gia dat toi thieu la " + MoneyFormatter.formatVnd(1250) + "!", result.errorMessage());
    }

    @Test
    void rejectsBlankBidInput() {
        DashboardBidFlow flow = new DashboardBidFlow();
        Auction auction = auctionWithHighestBid(1200, 50);

        BidValidationResult result = flow.validateBidInput(auction, "   ");

        assertFalse(result.ok());
        assertEquals("Vui lòng nhập số tiền!", result.errorMessage());
    }

    @Test
    void rejectsInvalidNumberInput() {
        DashboardBidFlow flow = new DashboardBidFlow();
        Auction auction = auctionWithHighestBid(1200, 50);

        BidValidationResult result = flow.validateBidInput(auction, "abc");

        assertFalse(result.ok());
        assertEquals("Gía không hợp lệ!", result.errorMessage());
    }

    @Test
    void rejectsNonPositiveBidAmount() {
        DashboardBidFlow flow = new DashboardBidFlow();
        Auction auction = auctionWithHighestBid(1200, 50);

        BidValidationResult result = flow.validateBidInput(auction, "0");

        assertFalse(result.ok());
        assertEquals("Gia dat phai lon hon 0!", result.errorMessage());
    }

    @Test
    void acceptsValidBidAndReturnsParsedAmount() {
        DashboardBidFlow flow = new DashboardBidFlow();
        Auction auction = auctionWithHighestBid(1200, 50);

        BidValidationResult result = flow.validateBidInput(auction, "1250");

        assertTrue(result.ok());
        assertEquals(1250.0, result.amount());
        assertNull(result.errorMessage());
    }

    @Test
    void mapsSuccessPlaceBidResponseToClearInputAction() {
        DashboardBidFlow flow = new DashboardBidFlow();

        PlaceBidActionResult result = flow.mapPlaceBidResponse(new SuccessResponse("ok"));

        assertTrue(result.clearInput());
        assertNull(result.errorMessage());
    }

    @Test
    void mapsErrorPlaceBidResponseToErrorMessage() {
        DashboardBidFlow flow = new DashboardBidFlow();

        PlaceBidActionResult result = flow.mapPlaceBidResponse(new ErrorResponse("invalid bid"));

        assertFalse(result.clearInput());
        assertEquals("Đặt giá thất bại: invalid bid", result.errorMessage());
    }

    @Test
    void mapsUnknownPlaceBidResponseToInvalidResponseMessage() {
        DashboardBidFlow flow = new DashboardBidFlow();

        PlaceBidActionResult result = flow.mapPlaceBidResponse(new Object());

        assertFalse(result.clearInput());
        assertEquals("Phản hồi đặt giá không hợp lệ!", result.errorMessage());
    }

    private static Auction auctionWithHighestBid(double highestBidAmount, double minStep) {
        Auction auction = new Auction(
                1L,
                10L,
                1000,
                minStep,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        auction.addBid(new Bid(1L, 1L, 5L, highestBidAmount, LocalDateTime.now()));
        return auction;
    }
}
