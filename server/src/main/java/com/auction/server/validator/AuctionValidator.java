package com.auction.server.validator;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.ValidationException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.AutoBid;

import java.time.LocalDateTime;

public final class AuctionValidator {

    private AuctionValidator() {
    }

    // =========================
    // CREATE
    // =========================

    public static void validateCreateAuction(Long id,
                                             Long itemId,
                                             boolean itemExists,
                                             LocalDateTime startTime,
                                             LocalDateTime endTime) {

        if (id == null) {
            throw new ValidationException(
                "Auction id cannot be null"
            );
        }

        if (itemId == null) {
            throw new ValidationException(
                "Item id cannot be null"
            );
        }

        if (!itemExists) {
            throw new ValidationException(
                "Item not found: " + itemId
            );
        }

        validateAuctionTime(startTime, endTime);
    }

    // =========================
    // UPDATE
    // =========================

    public static void validateUpdateAuction(Auction auction,
                                             LocalDateTime start,
                                             LocalDateTime end) {

        if (auction == null) {
            throw new ValidationException(
                "Auction not found"
            );
        }

        if (auction.getStatus() != AuctionStatus.OPEN) {
            throw new AuctionClosedException(
                "Cannot update auction once started"
            );
        }

        validateAuctionTime(start, end);
    }

    // =========================
    // PLACE BID
    // =========================

    public static void validatePlaceBid(Long auctionId,
                                        Long userId,
                                        double bidPrice) {

        if (auctionId == null) {
            throw new ValidationException(
                "Auction id cannot be null"
            );
        }

        if (userId == null) {
            throw new ValidationException(
                "User id cannot be null"
            );
        }

        if (bidPrice <= 0) {
            throw new ValidationException(
                "Bid price must be greater than 0"
            );
        }
    }

    // =========================
    // COMMON
    // =========================

    public static void validateAuctionExists(Auction auction,
                                             Long auctionId) {

        if (auction == null) {
            throw new ValidationException(
                "Auction not found: " + auctionId
            );
        }
    }

    public static void validateId(Long id) {

        if (id == null) {
            throw new ValidationException(
                "Id cannot be null"
            );
        }
    }

    // =========================
    // TIME VALIDATION
    // =========================

    private static void validateAuctionTime(LocalDateTime start,
                                            LocalDateTime end) {

        if (start == null || end == null) {
            throw new ValidationException(
                "Start/end time cannot be null"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (start.isBefore(now)) {
            throw new ValidationException(
                "Start time must be in the future"
            );
        }

        if (end.isBefore(now)) {
            throw new ValidationException(
                "End time must be in the future"
            );
        }

        if (start.isAfter(end)) {
            throw new ValidationException(
                "Start time must be before end time"
            );
        }
    }

    // =========================
    // AUTO-BID VALIDATION
    // =========================

    public static void validateSetAutoBid(Auction auction, double maxAmount) {
        validateAuctionExists(auction, (auction != null) ? auction.getId() : null);

        if (auction.getStatus() != AuctionStatus.RUNNING && auction.getStatus() != AuctionStatus.OPEN) {
            throw new ValidationException("Chỉ có thể đặt Auto-bid cho cuộc đấu giá đang mở hoặc đang chạy.");
        }

        double currentPrice = (auction.getHighestBid() != null)
                ? auction.getHighestBid().getAmount()
                : auction.getStartingPrice();

        if (maxAmount <= currentPrice) {
            throw new ValidationException(("Giá tối đa phải lớn hơn giá hiện tại (" + currentPrice + ")"));
        }
    }
}
