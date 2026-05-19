package com.auction.client.flow.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.auction.model.Art;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.network.dto.AuctionSummary;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DashboardAuctionListFlowTest {

    @Test
    void buildsAuctionRowsUsingCachedItemNameAndLeaderFallbacks() {
        DashboardAuctionListFlow flow = new DashboardAuctionListFlow(
                amount -> "money:" + amount,
                amount -> "vnd:" + amount
        );
        Auction namedItemAuction = auction(7L, 11L, AuctionStatus.RUNNING, 1000, 50,
                LocalDateTime.of(2026, 5, 19, 19, 11));
        Auction missingItemAuction = auction(8L, 22L, AuctionStatus.CANCELED, 2000, 0, null);

        List<DashboardAuctionRowData> rows = flow.buildRows(
                List.of(
                        summary(namedItemAuction, 5L, "bidder", 3000, Map.of()),
                        summary(missingItemAuction, 9L, " ", 1, Map.of())
                ),
                Map.of(7L, "6", 8L, "7"),
                Map.of(11L, new Art(11L, "13dwstffdsg", "desc", 1000, 1L))
        );

        assertEquals(2, rows.size());
        assertEquals("6", rows.get(0).id());
        assertEquals("13dwstffdsg", rows.get(0).name());
        assertEquals("money:3000.0", rows.get(0).currentPrice());
        assertEquals("bidder", rows.get(0).leader());
        assertEquals("vnd:50.0", rows.get(0).minStep());
        assertEquals("19:11 19/05", rows.get(0).time());
        assertEquals("RUNNING", rows.get(0).status());
        assertEquals(namedItemAuction, rows.get(0).auction());

        assertEquals("Item #22", rows.get(1).name());
        assertEquals("User 9", rows.get(1).leader());
        assertEquals("N/A", rows.get(1).minStep());
        assertEquals("N/A", rows.get(1).time());
        assertEquals("CANCELED", rows.get(1).status());
    }

    @Test
    void usesDashWhenAuctionHasNoLeader() {
        DashboardAuctionListFlow flow = new DashboardAuctionListFlow(
                amount -> "money:" + amount,
                amount -> "vnd:" + amount
        );
        Auction auction = auction(9L, 33L, AuctionStatus.FINISHED, 1000, 1, null);

        List<DashboardAuctionRowData> rows = flow.buildRows(
                List.of(summary(auction, null, null, 4, Map.of())),
                Map.of(9L, "3"),
                Map.of()
        );

        assertEquals("--", rows.get(0).leader());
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

    private static Auction auction(
            Long auctionId,
            Long itemId,
            AuctionStatus status,
            double startingPrice,
            double minStep,
            LocalDateTime endTime
    ) {
        return new Auction(
                auctionId,
                itemId,
                startingPrice,
                minStep,
                LocalDateTime.now().minusHours(1),
                endTime,
                status
        );
    }
}
