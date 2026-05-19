package com.auction.client.flow.seller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.network.dto.UpdateAuctionRequest;
import java.time.LocalDateTime;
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
