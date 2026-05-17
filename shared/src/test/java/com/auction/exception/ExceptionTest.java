package com.auction.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExceptionTest {

    @Test
    void customExceptionsKeepMessage() {
        AuthenticationException auth = new AuthenticationException("auth-failed");
        ValidationException validation = new ValidationException("invalid-data");
        InvalidBidException bid = new InvalidBidException("invalid-bid");
        AuctionClosedException closed = new AuctionClosedException("closed");

        assertEquals("auth-failed", auth.getMessage());
        assertEquals("invalid-data", validation.getMessage());
        assertEquals("invalid-bid", bid.getMessage());
        assertEquals("closed", closed.getMessage());
    }
}
