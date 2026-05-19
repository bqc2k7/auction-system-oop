package com.auction.client.flow.seller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.UpdateAuctionRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SellerAuctionFlowTest {

    @Test
    void rejectsSaveWhenStartOrEndTimeHasInvalidFormat() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction selectedAuction = openAuction(11L, 101L);

        SellerAuctionSaveDecision decision = flow.validateSaveInput(
                selectedAuction,
                "invalid-time",
                "2026-05-20 10:00",
                "100",
                LocalDateTime.of(2026, 5, 19, 9, 0)
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Thời gian phải có dạng yyyy-MM-dd HH:mm.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenStartTimeIsNotInFuture() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction selectedAuction = openAuction(11L, 101L);

        SellerAuctionSaveDecision decision = flow.validateSaveInput(
                selectedAuction,
                "2026-05-19 09:00",
                "2026-05-19 10:00",
                "100",
                LocalDateTime.of(2026, 5, 19, 9, 0)
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Thời gian bắt đầu phải ở tương lai.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenEndTimeIsNotAfterStartTime() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction selectedAuction = openAuction(11L, 101L);

        SellerAuctionSaveDecision decision = flow.validateSaveInput(
                selectedAuction,
                "2026-05-19 10:00",
                "2026-05-19 10:00",
                "100",
                LocalDateTime.of(2026, 5, 19, 9, 0)
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Thời gian kết thúc phải sau thời gian bắt đầu.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenMinStepIsNotNumber() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction selectedAuction = openAuction(11L, 101L);

        SellerAuctionSaveDecision decision = flow.validateSaveInput(
                selectedAuction,
                "2026-05-19 10:00",
                "2026-05-19 11:00",
                "abc",
                LocalDateTime.of(2026, 5, 19, 9, 0)
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Bước nhảy tối thiểu phải là số lớn hơn 0.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void rejectsSaveWhenMinStepIsNotPositive() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction selectedAuction = openAuction(11L, 101L);

        SellerAuctionSaveDecision decision = flow.validateSaveInput(
                selectedAuction,
                "2026-05-19 10:00",
                "2026-05-19 11:00",
                "0",
                LocalDateTime.of(2026, 5, 19, 9, 0)
        );

        assertFalse(decision.shouldSendRequest());
        assertEquals("Bước nhảy tối thiểu phải là số lớn hơn 0.", decision.errorMessage());
        assertNull(decision.request());
    }

    @Test
    void validSaveBuildsUpdateAuctionRequest() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction selectedAuction = openAuction(11L, 101L);

        SellerAuctionSaveDecision decision = flow.validateSaveInput(
                selectedAuction,
                "2026-05-19 10:00",
                "2026-05-19 11:00",
                "250",
                LocalDateTime.of(2026, 5, 19, 9, 0)
        );

        assertTrue(decision.shouldSendRequest());
        assertNull(decision.errorMessage());
        assertNotNull(decision.request());
        UpdateAuctionRequest request = decision.request();
        assertEquals(11L, request.getAuctionId());
        assertEquals(LocalDateTime.of(2026, 5, 19, 10, 0), request.getStartTime());
        assertEquals(LocalDateTime.of(2026, 5, 19, 11, 0), request.getEndTime());
        assertEquals(250.0, request.getMinStep(), 0.001);
    }

    @Test
    void filterSellerAuctionsReturnsOnlyAuctionsOwnedBySeller() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction sellerAuction = openAuction(21L, 101L);
        Auction otherAuction = openAuction(22L, 202L);
        List<AuctionSummary> summaries = List.of(
                new AuctionSummary(sellerAuction, null, null, 1000.0, Map.of()),
                new AuctionSummary(otherAuction, null, null, 1000.0, Map.of())
        );

        List<Auction> filtered = flow.filterSellerAuctions(summaries, Set.of(101L));

        assertEquals(1, filtered.size());
        assertEquals(21L, filtered.get(0).getId());
    }

    @Test
    void filterSellerAuctionsKeepsInputOrderForSellerAuctions() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction first = openAuction(31L, 101L);
        Auction second = openAuction(32L, 101L);
        Auction other = openAuction(33L, 202L);
        List<AuctionSummary> summaries = List.of(
                new AuctionSummary(second, null, null, 1000.0, Map.of()),
                new AuctionSummary(other, null, null, 1000.0, Map.of()),
                new AuctionSummary(first, null, null, 1000.0, Map.of())
        );

        List<Auction> filtered = flow.filterSellerAuctions(summaries, Set.of(101L));

        assertEquals(2, filtered.size());
        assertEquals(32L, filtered.get(0).getId());
        assertEquals(31L, filtered.get(1).getId());
    }

    @Test
    void buildAuctionRowsFiltersBySellerItemsAndDecoratesDisplayIds() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction sellerAuction = openAuction(41L, 101L);
        Auction otherAuction = openAuction(42L, 202L);
        List<AuctionSummary> summaries = List.of(
                new AuctionSummary(sellerAuction, null, null, 1000.0, Map.of()),
                new AuctionSummary(otherAuction, null, null, 1000.0, Map.of())
        );

        List<SellerAuctionFlow.SellerAuctionRowData> rows = flow.buildAuctionRows(
                summaries,
                Set.of(101L),
                Map.of(41L, "7")
        );

        assertEquals(1, rows.size());
        assertEquals(41L, rows.get(0).auction().getId());
        assertEquals("7", rows.get(0).displayId());
    }

    @Test
    void buildAuctionRowsUsesNotAvailableDisplayIdWhenDashboardDisplayIdIsMissing() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        Auction sellerAuction = openAuction(43L, 101L);
        List<AuctionSummary> summaries = List.of(
                new AuctionSummary(sellerAuction, null, null, 1000.0, Map.of())
        );

        List<SellerAuctionFlow.SellerAuctionRowData> rows = flow.buildAuctionRows(
                summaries,
                Set.of(101L),
                Map.of()
        );

        assertEquals(1, rows.size());
        assertEquals("N/A", rows.get(0).displayId());
    }

    @Test
    void buildAuctionRowsDoesNotRefreshAuctionStatus() {
        SellerAuctionFlow flow = new SellerAuctionFlow();
        LocalDateTime now = LocalDateTime.now();
        Auction sellerAuction = new Auction(
                44L,
                101L,
                1000.0,
                100.0,
                now.minusHours(2),
                now.minusHours(1),
                AuctionStatus.OPEN
        );
        List<AuctionSummary> summaries = List.of(
                new AuctionSummary(sellerAuction, null, null, 1000.0, Map.of())
        );

        List<SellerAuctionFlow.SellerAuctionRowData> rows = flow.buildAuctionRows(
                summaries,
                Set.of(101L),
                Map.of(44L, "1")
        );

        assertEquals(1, rows.size());
        assertEquals(AuctionStatus.OPEN, rows.get(0).auction().getStatus());
    }

    private static Auction openAuction(Long auctionId, Long itemId) {
        return new Auction(
                auctionId,
                itemId,
                1000.0,
                100.0,
                LocalDateTime.of(2026, 5, 20, 9, 0),
                LocalDateTime.of(2026, 5, 20, 11, 0),
                AuctionStatus.OPEN
        );
    }
}
