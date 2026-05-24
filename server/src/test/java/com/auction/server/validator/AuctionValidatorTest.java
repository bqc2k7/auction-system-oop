package com.auction.server.validator;

import com.auction.exception.AuctionClosedException;
import com.auction.exception.ValidationException;
import com.auction.model.Auction;
import com.auction.model.AuctionStatus;
import com.auction.model.Bid;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuctionValidatorTest {

    @Test
    void testValidateCreateAuctionAcceptsExistingItemWithFutureTime() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        assertDoesNotThrow(() -> AuctionValidator.validateCreateAuction(1L, true, start, end));
    }

    @Test
    void testValidateCreateAuctionRejectsNullItemId() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateCreateAuction(null, true, start, end));
    }

    @Test
    void testValidateCreateAuctionRejectsMissingItem() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateCreateAuction(1L, false, start, end));
    }

    @Test
    void testValidateCreateAuctionRejectsNullStartTime() {
        LocalDateTime end = LocalDateTime.now().plusHours(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateCreateAuction(1L, true, null, end));
    }

    @Test
    void testValidateCreateAuctionRejectsPastStartTime() {
        LocalDateTime start = LocalDateTime.now().minusMinutes(1);
        LocalDateTime end = LocalDateTime.now().plusHours(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateCreateAuction(1L, true, start, end));
    }

    @Test
    void testValidateCreateAuctionRejectsPastEndTime() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = LocalDateTime.now().minusMinutes(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateCreateAuction(1L, true, start, end));
    }

    @Test
    void testValidateCreateAuctionRejectsStartAtEndTime() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateCreateAuction(1L, true, start, start));
    }

    @Test
    void testValidateUpdateAuctionRejectsMissingAuction() {
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateUpdateAuction(null, start, end));
    }

    @Test
    void testValidateUpdateAuctionRejectsClosedAuction() {
        Auction auction = auction(AuctionStatus.FINISHED, 100.0, null);
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        assertThrows(AuctionClosedException.class,
                () -> AuctionValidator.validateUpdateAuction(auction, start, end));
    }

    @Test
    void testValidateUpdateAuctionAcceptsOpenAuctionWithFutureTime() {
        Auction auction = auction(AuctionStatus.OPEN, 100.0, null);
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        LocalDateTime end = start.plusHours(1);

        assertDoesNotThrow(() -> AuctionValidator.validateUpdateAuction(auction, start, end));
    }

    @Test
    void testValidatePlaceBidRejectsNullAuctionId() {
        assertThrows(ValidationException.class,
                () -> AuctionValidator.validatePlaceBid(null, 1L, 10.0));
    }

    @Test
    void testValidatePlaceBidRejectsNullUserId() {
        assertThrows(ValidationException.class,
                () -> AuctionValidator.validatePlaceBid(1L, null, 10.0));
    }

    @Test
    void testValidatePlaceBidRejectsNonPositivePrice() {
        assertThrows(ValidationException.class,
                () -> AuctionValidator.validatePlaceBid(1L, 2L, 0.0));
    }

    @Test
    void testValidatePlaceBidAcceptsValidInput() {
        assertDoesNotThrow(() -> AuctionValidator.validatePlaceBid(1L, 2L, 10.0));
    }

    @Test
    void testValidateAuctionExistsRejectsMissingAuction() {
        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateAuctionExists(null, 1L));
    }

    @Test
    void testValidateAuctionExistsAcceptsPresentAuction() {
        assertDoesNotThrow(() -> AuctionValidator.validateAuctionExists(auction(AuctionStatus.OPEN, 100.0, null), 1L));
    }

    @Test
    void testValidateIdRejectsNullId() {
        assertThrows(ValidationException.class, () -> AuctionValidator.validateId(null));
    }

    @Test
    void testValidateIdAcceptsPresentId() {
        assertDoesNotThrow(() -> AuctionValidator.validateId(1L));
    }

    @Test
    void testValidateSetAutoBidAcceptsOpenAuctionAboveStartingPrice() {
        Auction auction = auction(AuctionStatus.OPEN, 100.0, null);

        assertDoesNotThrow(() -> AuctionValidator.validateSetAutoBid(auction, 150.0));
    }

    @Test
    void testValidateSetAutoBidAcceptsRunningAuctionAboveHighestBid() {
        Auction auction = auction(AuctionStatus.RUNNING, 100.0, new Bid(1L, 1L, 2L, 120.0, LocalDateTime.now()));

        assertDoesNotThrow(() -> AuctionValidator.validateSetAutoBid(auction, 150.0));
    }

    @Test
    void testValidateSetAutoBidRejectsMissingAuction() {
        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateSetAutoBid(null, 150.0));
    }

    @Test
    void testValidateSetAutoBidRejectsFinishedAuction() {
        Auction auction = auction(AuctionStatus.FINISHED, 100.0, null);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateSetAutoBid(auction, 150.0));
    }

    @Test
    void testValidateSetAutoBidRejectsMaxAmountAtCurrentPrice() {
        Auction auction = auction(AuctionStatus.OPEN, 100.0, null);

        assertThrows(ValidationException.class,
                () -> AuctionValidator.validateSetAutoBid(auction, 100.0));
    }

    private Auction auction(AuctionStatus status, double startingPrice, Bid highestBid) {
        LocalDateTime startTime = (highestBid == null)
                ? LocalDateTime.now().plusMinutes(10)
                : LocalDateTime.now().minusMinutes(10);

        Auction auction = new Auction(
                1L,
                1L,
                startingPrice,
                startTime,
                LocalDateTime.now().plusHours(1),
                status
        );
        if (highestBid != null) {
            auction.addBid(highestBid);
        }
        return auction;
    }
}
