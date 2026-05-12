package com.auction.server.validator;

import com.auction.exception.AuctionClosedException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;

import java.time.LocalDateTime;

public final class AuctionValidator {

    private AuctionValidator() {
    }

    // =========================
    // CREATE
    // =========================

    public static void validateCreateAuction(Long id,
                                             Long itemId,
                                             LocalDateTime startTime,
                                             LocalDateTime endTime) {

        if (id == null) {
            throw new IllegalArgumentException(
                "Auction id cannot be null"
            );
        }

        if (itemId == null) {
            throw new IllegalArgumentException(
                "Item id cannot be null"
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
            throw new IllegalArgumentException(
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
            throw new IllegalArgumentException(
                "Auction id cannot be null"
            );
        }

        if (userId == null) {
            throw new IllegalArgumentException(
                "User id cannot be null"
            );
        }

        if (bidPrice <= 0) {
            throw new IllegalArgumentException(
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
            throw new IllegalArgumentException(
                "Auction not found: " + auctionId
            );
        }
    }

    public static void validateId(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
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
            throw new IllegalArgumentException(
                "Start/end time cannot be null"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (start.isBefore(now)) {
            throw new IllegalArgumentException(
                "Start time must be in the future"
            );
        }

        if (end.isBefore(now)) {
            throw new IllegalArgumentException(
                "End time must be in the future"
            );
        }

        if (start.isAfter(end)) {
            throw new IllegalArgumentException(
                "Start time must be before end time"
            );
        }
    }
}
