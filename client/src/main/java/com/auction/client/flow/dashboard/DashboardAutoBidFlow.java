package com.auction.client.flow.dashboard;

import com.auction.model.Auction;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.SuccessResponse;
import com.auction.util.BidIncrementUtil;
import java.util.Map;
import java.util.Objects;

public class DashboardAutoBidFlow {

    public AutoBidToggleDecision validateToggleInput(
            Auction selectedAuction,
            String maxPriceInput,
            Map<Long, Double> localAutoBids
    ) {
        if (selectedAuction == null) {
            return AutoBidToggleDecision.invalid("Vui lòng chọn một phiên đấu giá!");
        }

        Long auctionId = selectedAuction.getId();
        if (auctionId == null) {
            return AutoBidToggleDecision.invalid("Vui lòng chọn một phiên đấu giá hợp lệ!");
        }
        if (localAutoBids != null && localAutoBids.containsKey(auctionId)) {
            return AutoBidToggleDecision.requestToggleOff(auctionId);
        }

        if (maxPriceInput == null || maxPriceInput.trim().isEmpty()) {
            return AutoBidToggleDecision.invalid("Vui lòng nhập một số hợp lệ cho giá tối đa.");
        }
        double parsedMaxAmount;
        try {
            parsedMaxAmount = Double.parseDouble(maxPriceInput.trim());
        } catch (NumberFormatException e) {
            return AutoBidToggleDecision.invalid("Vui lòng nhập một số hợp lệ cho giá tối đa.");
        }
        if (parsedMaxAmount <= 0) {
            return AutoBidToggleDecision.invalid("Vui lòng nhập một số hợp lệ cho giá tối đa.");
        }
        return AutoBidToggleDecision.requestToggleOn(auctionId, parsedMaxAmount);
    }

    public AutoBidRetryDecision handleOutbidDialogInput(String newMaxStr, Long auctionId, double nextBid) {
        if (newMaxStr == null || newMaxStr.trim().isEmpty()) {
            return AutoBidRetryDecision.invalid("Giá nhập vào không hợp lệ, vui lòng thử lại.");
        }
        try {
            double newMax = Double.parseDouble(newMaxStr.trim());
            if (newMax <= 0) {
                return AutoBidRetryDecision.invalid("Giá nhập vào không hợp lệ, vui lòng thử lại.");
            }
            return AutoBidRetryDecision.request(auctionId, newMax);
        } catch (NumberFormatException e) {
            return AutoBidRetryDecision.invalid("Giá nhập vào không hợp lệ, vui lòng thử lại.");
        }
    }

    public AutoBidRetryServerResult handleRetryResponse(Object response, Long auctionId, double submittedMaxAmount) {
        if (response instanceof SuccessResponse) {
            return AutoBidRetryServerResult.success(submittedMaxAmount);
        }
        if (response instanceof ErrorResponse error) {
            return AutoBidRetryServerResult.error("Bật Auto-bid thất bại: " + error.message());
        }
        return AutoBidRetryServerResult.error("Bật Auto-bid thất bại.");
    }


    public AutoBidOutbidDecision decideOutbidHandling(
            Long outbidAuctionId,
            double currentPrice,
            double serverNextBid,
            double serverMaxAmount,
            Map<Long, Double> localAutoBids,
            Auction selectedAuction
    ) {
        String maxAmountDisplay = resolveMaxAmountDisplay(outbidAuctionId, serverMaxAmount, localAutoBids);
        boolean isSelectedOutbidAuction = selectedAuction != null
                && Objects.equals(selectedAuction.getId(), outbidAuctionId);
        if (!isSelectedOutbidAuction) {
            return new AutoBidOutbidDecision(maxAmountDisplay, 0, false, false);
        }

        double nextBid = serverNextBid > 0
                ? serverNextBid
                : calculateFallbackNextBid(currentPrice, selectedAuction.getMinStep());

        return new AutoBidOutbidDecision(maxAmountDisplay, nextBid, true, true);
    }

    private String resolveMaxAmountDisplay(
            Long outbidAuctionId,
            double serverMaxAmount,
            Map<Long, Double> localAutoBids
    ) {
        if (serverMaxAmount > 0) {
            return String.valueOf(serverMaxAmount);
        }
        if (localAutoBids == null) {
            return "N/A";
        }
        Double localMaxAmount = localAutoBids.get(outbidAuctionId);
        return localMaxAmount == null ? "N/A" : String.valueOf(localMaxAmount);
    }

    private double calculateFallbackNextBid(double currentPrice, double minStep) {
        double dynamicIncrement = BidIncrementUtil.calculateIncrement(currentPrice);
        double actualStep = Math.max(dynamicIncrement, minStep);
        return currentPrice + actualStep;
    }
}
