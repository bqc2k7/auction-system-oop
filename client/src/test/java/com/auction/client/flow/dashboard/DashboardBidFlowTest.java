package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.client.MoneyFormatter;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

    @Test
    void filtersAuctionsByStatusAndSearchAcrossItemNameDisplayIdAndItemId() {
        DashboardBidFlow flow = new DashboardBidFlow();
        Auction openAuction = auction(7L, 11L, AuctionStatus.OPEN, 1000, 100, null);
        Auction runningAuction = auction(8L, 22L, AuctionStatus.RUNNING, 1500, 100, null);

        List<AuctionSummary> filtered = flow.filterAuctionSummaries(
                List.of(
                        summary(openAuction, null, null, 1000, Map.of()),
                        summary(runningAuction, null, null, 1500, Map.of())
                ),
                "OPEN",
                "laptop",
                Map.of(7L, "1", 8L, "2"),
                Map.of(11L, "Laptop Pro", 22L, "Camera")
        );

        assertEquals(1, filtered.size());
        assertEquals(openAuction, filtered.get(0).auction());
    }

    private static Auction auctionWithHighestBid(double highestBidAmount, double minStep) {
        Auction auction = auction(1L, 10L, AuctionStatus.RUNNING, 1000, minStep, null);
        auction.addBid(new Bid(1L, 1L, 5L, highestBidAmount, LocalDateTime.now()));
        return auction;
    }

    private static Auction auction(
            Long auctionId,
            Long itemId,
            AuctionStatus status,
            double startingPrice,
            double minStep,
            Bid highestBid
    ) {
        Auction auction = new Auction(
                auctionId,
                itemId,
                startingPrice,
                minStep,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                status
        );
        if (highestBid != null) {
            auction.addBid(highestBid);
        }
        return auction;
    }

    private static AuctionSummary summary(
            Auction auction,
            Long highestBidderId,
            String highestBidderName,
            double currentAmount,
            Map<Long, String> bidderNamesById
    ) {
        return new AuctionSummary(auction, highestBidderId, highestBidderName, currentAmount, bidderNamesById);
    }
}
