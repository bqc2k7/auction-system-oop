package com.auction.client.flow.dashboard;

import com.auction.model.Auction;
import com.auction.model.Bid;
import com.auction.model.Item;
import com.auction.network.dto.AuctionSummary;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;

public class DashboardDetailFlow {

    private static final String MISSING_ITEM_DESCRIPTION = "Client chưa có chi tiết Item này trong phiên hiện tại";

    private final DoubleFunction<String> moneyFormatter;

    public DashboardDetailFlow(DoubleFunction<String> moneyFormatter) {
        this.moneyFormatter = moneyFormatter;
    }

    public DashboardDetailData buildDetail(AuctionSummary selectedSummary, Item selectedItem) {
        Auction auction = selectedSummary.auction();
        String productName = selectedItem != null
                ? selectedItem.getName()
                : "Item #" + auction.getItemId();
        String description = selectedItem != null
                ? selectedItem.getDescription()
                : MISSING_ITEM_DESCRIPTION;
        Map<Long, String> bidderNamesById = selectedSummary.bidderNamesById() == null
                ? Map.of()
                : selectedSummary.bidderNamesById();

        return new DashboardDetailData(
                productName,
                description,
                moneyFormatter.apply(auction.getStartingPrice()),
                moneyFormatter.apply(resolveCurrentPrice(selectedSummary)),
                resolveMinStepText(auction),
                buildBidHistoryRows(auction, bidderNamesById),
                bidderNamesById
        );
    }

    private List<String> buildBidHistoryRows(Auction auction, Map<Long, String> bidderNamesById) {
        if (auction.getBids() == null || auction.getBids().isEmpty()) {
            return List.of();
        }

        return auction.getBids().stream()
                .sorted(Comparator.comparing(Bid::getTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(bid -> formatBidderName(bid.getBidderId(), bidderNamesById)
                        + " - " + moneyFormatter.apply(bid.getAmount()))
                .toList();
    }

    private String formatBidderName(Long bidderId, Map<Long, String> bidderNamesById) {
        if (bidderId == null) {
            return "User";
        }
        String bidderName = bidderNamesById.get(bidderId);
        return bidderName != null && !bidderName.isBlank() ? bidderName : "User " + bidderId;
    }

    private double resolveCurrentPrice(AuctionSummary selectedSummary) {
        if (selectedSummary.currentAmount() > 0) {
            return selectedSummary.currentAmount();
        }

        Bid highestBid = selectedSummary.auction().getHighestBid();
        if (highestBid != null) {
            return highestBid.getAmount();
        }
        return selectedSummary.auction().getStartingPrice();
    }

    private String resolveMinStepText(Auction auction) {
        return auction.getMinStep() > 0 ? moneyFormatter.apply(auction.getMinStep()) : "N/A";
    }
}
