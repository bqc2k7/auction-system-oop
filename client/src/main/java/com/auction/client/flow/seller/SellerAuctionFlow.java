package com.auction.client.flow.seller;

import com.auction.client.AuctionDisplayIds;
import com.auction.model.Auction;
import com.auction.network.dto.AuctionSummary;
import com.auction.network.dto.UpdateAuctionRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SellerAuctionFlow {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public List<Auction> filterSellerAuctions(Collection<AuctionSummary> summaries, Set<Long> sellerItemIds) {
        return summaries.stream()
                .map(AuctionSummary::auction)
                .filter(auction -> sellerItemIds.contains(auction.getItemId()))
                .toList();
    }

    public List<SellerAuctionRowData> buildAuctionRows(
            Collection<AuctionSummary> summaries,
            Set<Long> sellerItemIds,
            Map<Long, String> displayIds
    ) {
        return filterSellerAuctions(summaries, sellerItemIds).stream()
                .map(auction -> new SellerAuctionRowData(
                        auction,
                        AuctionDisplayIds.resolve(displayIds, auction.getId())
                ))
                .toList();
    }

    public record SellerAuctionRowData(Auction auction, String displayId) {
    }

    public SellerAuctionSaveDecision validateSaveInput(
            Auction selectedAuction,
            String startText,
            String endText,
            String minStepText,
            LocalDateTime now
    ) {
        LocalDateTime start = parseTime(startText);
        LocalDateTime end = parseTime(endText);
        if (start == null || end == null) {
            return SellerAuctionSaveDecision.invalid("Thời gian phải có dạng yyyy-MM-dd HH:mm.");
        }
        if (!start.isAfter(now)) {
            return SellerAuctionSaveDecision.invalid("Thời gian bắt đầu phải ở tương lai.");
        }
        if (!end.isAfter(start)) {
            return SellerAuctionSaveDecision.invalid("Thời gian kết thúc phải sau thời gian bắt đầu.");
        }
        Double minStep = parsePositiveNumber(minStepText);
        if (minStep == null) {
            return SellerAuctionSaveDecision.invalid("Bước nhảy tối thiểu phải là số lớn hơn 0.");
        }

        return SellerAuctionSaveDecision.valid(
                new UpdateAuctionRequest(selectedAuction.getId(), start, end, minStep)
        );
    }

    private LocalDateTime parseTime(String text) {
        try {
            return LocalDateTime.parse(text.trim(), DATE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private Double parsePositiveNumber(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
