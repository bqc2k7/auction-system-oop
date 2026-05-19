package com.auction.client.flow.dashboard;

import com.auction.model.Auction;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;

public class DashboardAuctionListFlow {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM");

    private final DoubleFunction<String> moneyFormatter;
    private final DoubleFunction<String> vndFormatter;

    public DashboardAuctionListFlow(DoubleFunction<String> moneyFormatter, DoubleFunction<String> vndFormatter) {
        this.moneyFormatter = moneyFormatter;
        this.vndFormatter = vndFormatter;
    }

    public List<DashboardAuctionRowData> buildRows(
            List<AuctionSummary> summaries,
            Map<Long, String> auctionDisplayIds,
            Map<Long, Item> itemsById
    ) {
        if (summaries == null) {
            return List.of();
        }

        return summaries.stream()
                .map(summary -> toRow(summary, auctionDisplayIds, itemsById))
                .toList();
    }

    private DashboardAuctionRowData toRow(
            AuctionSummary summary,
            Map<Long, String> auctionDisplayIds,
            Map<Long, Item> itemsById
    ) {
        Auction auction = summary.auction();
        Item item = auction.getItemId() == null ? null : itemsById.get(auction.getItemId());
        String id = resolveDisplayId(auction, auctionDisplayIds);
        String name = item != null ? item.getName() : "Item #" + auction.getItemId();
        String currentPrice = moneyFormatter.apply(summary.currentAmount());
        String leader = resolveLeader(summary);
        String minStep = auction.getMinStep() > 0 ? vndFormatter.apply(auction.getMinStep()) : "N/A";
        String time = auction.getEndTime() == null ? "N/A" : auction.getEndTime().format(TIME_FORMATTER);
        String status = auction.getStatus().toString();

        return new DashboardAuctionRowData(id, name, currentPrice, leader, minStep, time, status, auction);
    }

    private String resolveDisplayId(Auction auction, Map<Long, String> auctionDisplayIds) {
        if (auction == null || auction.getId() == null) {
            return "N/A";
        }
        String mapped = auctionDisplayIds.get(auction.getId());
        return mapped != null ? mapped : "N/A";
    }

    private String resolveLeader(AuctionSummary summary) {
        if (summary.highestBidderName() != null && !summary.highestBidderName().isBlank()) {
            return summary.highestBidderName();
        }
        if (summary.highestBidderId() != null) {
            return "User " + summary.highestBidderId();
        }
        return "--";
    }
}
