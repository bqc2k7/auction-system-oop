package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DashboardDetailFlowTest {

    @Test
    void buildsDetailDataFromSummaryAndItem() {
        DashboardDetailFlow flow = new DashboardDetailFlow(amount -> "money:" + amount);
        LocalDateTime bidTime = LocalDateTime.now();
        Auction auction = auction(1L, 10L, 1000, 50,
                new Bid(1L, 1L, 5L, 1200, bidTime));
        Item item = new Art(10L, "Painting", "Oil", 1000, 9L);
        AuctionSummary summary = summary(auction, 5L, "Alice", 1250, Map.of(5L, "Alice"));

        DashboardDetailData detail = flow.buildDetail(summary, item);

        assertEquals("Painting", detail.productName());
        assertEquals("Oil", detail.description());
        assertEquals("money:1000.0", detail.startingPriceText());
        assertEquals("money:1250.0", detail.currentPriceText());
        assertEquals("money:50.0", detail.minStepText());
        assertEquals(List.of("Alice - money:1200.0"), detail.bidHistoryRows());
        assertEquals(Map.of(5L, "Alice"), detail.bidderNamesById());
    }

    @Test
    void usesFallbackTextsWhenSelectedItemIsMissing() {
        DashboardDetailFlow flow = new DashboardDetailFlow(amount -> "money:" + amount);
        Auction auction = auction(7L, 44L, 1000, 0, null);
        AuctionSummary summary = summary(auction, null, null, 1000, Map.of());

        DashboardDetailData detail = flow.buildDetail(summary, null);

        assertEquals("Item #44", detail.productName());
        assertEquals("Client chưa có chi tiết Item này trong phiên hiện tại", detail.description());
        assertEquals("N/A", detail.minStepText());
    }

    @Test
    void fallsBackToHighestBidWhenSummaryCurrentAmountIsNotUsable() {
        DashboardDetailFlow flow = new DashboardDetailFlow(amount -> "money:" + amount);
        Auction auction = auction(8L, 55L, 1000, 50,
                new Bid(2L, 8L, 6L, 1400, LocalDateTime.now()));
        AuctionSummary summary = summary(auction, 6L, "Bob", 0, Map.of(6L, "Bob"));

        DashboardDetailData detail = flow.buildDetail(summary, new Art(55L, "Camera", "Desc", 1000, 1L));

        assertEquals("money:1400.0", detail.currentPriceText());
    }

    @Test
    void fallsBackToStartingPriceWhenSummaryCurrentAmountAndHighestBidAreNotUsable() {
        DashboardDetailFlow flow = new DashboardDetailFlow(amount -> "money:" + amount);
        Auction auction = auction(9L, 66L, 1800, 50, null);
        AuctionSummary summary = summary(auction, null, null, 0, Map.of());

        DashboardDetailData detail = flow.buildDetail(summary, new Art(66L, "Watch", "Desc", 1800, 1L));

        assertEquals("money:1800.0", detail.currentPriceText());
    }

    @Test
    void sortsBidHistoryByNewestFirstAndNullTimeLast() {
        DashboardDetailFlow flow = new DashboardDetailFlow(amount -> "money:" + amount);
        Auction auction = auction(10L, 77L, 1000, 50, null);
        LocalDateTime older = LocalDateTime.now().minusMinutes(10);
        LocalDateTime newer = LocalDateTime.now();
        Bid oldBid = new Bid(11L, 10L, 1L, 1200, older);
        Bid newBid = new Bid(12L, 10L, 2L, 1300, newer);
        Bid nullTimeBid = new Bid(13L, 10L, 3L, 1400, null);
        auction.addBid(oldBid);
        auction.addBid(newBid);
        auction.addBid(nullTimeBid);
        AuctionSummary summary = summary(auction, 2L, "User 2", 1300, Map.of(1L, "A", 2L, "B", 3L, "C"));

        DashboardDetailData detail = flow.buildDetail(summary, new Art(77L, "Phone", "Desc", 1000, 1L));

        assertEquals(
                List.of("B - money:1300.0", "A - money:1200.0", "C - money:1400.0"),
                detail.bidHistoryRows()
        );
    }

    @Test
    void appliesBidderFallbackForNullIdAndMissingName() {
        DashboardDetailFlow flow = new DashboardDetailFlow(amount -> "money:" + amount);
        Auction auction = auction(11L, 88L, 1000, 50, null);
        Bid nullIdBid = new Bid(21L, 11L, null, 1200, LocalDateTime.now().minusMinutes(2));
        Bid missingNameBid = new Bid(22L, 11L, 9L, 1300, LocalDateTime.now().minusMinutes(1));
        auction.addBid(nullIdBid);
        auction.addBid(missingNameBid);
        AuctionSummary summary = summary(auction, 9L, "", 1300, Map.of(9L, " "));

        DashboardDetailData detail = flow.buildDetail(summary, new Art(88L, "Ring", "Desc", 1000, 1L));

        assertEquals(List.of("User 9 - money:1300.0", "User - money:1200.0"), detail.bidHistoryRows());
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

    private static Auction auction(Long auctionId, Long itemId, double startingPrice, double minStep, Bid bid) {
        Auction auction = new Auction(
                auctionId,
                itemId,
                startingPrice,
                minStep,
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(1),
                AuctionStatus.RUNNING
        );
        if (bid != null) {
            try {
                Field highestBidField = Auction.class.getDeclaredField("highestBid");
                highestBidField.setAccessible(true);
                highestBidField.set(auction, bid);

                Field bidsField = Auction.class.getDeclaredField("bids");
                bidsField.setAccessible(true);
                @SuppressWarnings("unchecked")
                List<Bid> bids = (List<Bid>) bidsField.get(auction);
                bids.add(bid);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return auction;
    }
}
