package com.auction.client.flow.dashboard;

import java.util.List;
import java.util.Map;

public record DashboardDetailData(
        String productName,
        String description,
        String startingPriceText,
        String currentPriceText,
        String minStepText,
        List<String> bidHistoryRows,
        Map<Long, String> bidderNamesById
) {
}
