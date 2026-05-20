package com.auction.client.flow.login;

import com.auction.model.User;
import com.auction.network.dto.ErrorResponse;
import com.auction.network.dto.LoginResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginFlowTest {

    private final LoginFlow flow = new LoginFlow();

    // --- validateInput ---

    @Test
    void validateInputRejectsEmptyUsername() {
        LoginValidationResult result = flow.validateInput("", "secret");

        assertFalse(result.ok());
        assertNotNull(result.errorMessage());
    }

    @Test
    void validateInputRejectsEmptyPassword() {
        LoginValidationResult result = flow.validateInput("alice", "");

        assertFalse(result.ok());
        assertNotNull(result.errorMessage());
    }

    @Test
    void validateInputAcceptsNonEmptyCredentials() {
        LoginValidationResult result = flow.validateInput("alice", "secret");

        assertTrue(result.ok());
        assertNull(result.errorMessage());
    }

    // --- mapResponse ---

    @Test
    void mapResponseReturnsSuccessWithUserOnLoginResponse() {
        User user = new com.auction.model.Bidder(1L, "alice", "pw", "a@a.com", "addr");
        LoginResponseAction action = flow.mapResponse(new LoginResponse(user));

        assertEquals(LoginResponseAction.Kind.SUCCESS, action.kind());
        assertEquals(user, action.user());
        assertNull(action.errorMessage());
    }

    @Test
    void mapResponseReturnsErrorMessageOnErrorResponse() {
        LoginResponseAction action = flow.mapResponse(new ErrorResponse("wrong password"));

        assertEquals(LoginResponseAction.Kind.ERROR, action.kind());
        assertEquals("wrong password", action.errorMessage());
        assertNull(action.user());
    }

    @Test
    void mapResponseReturnsUnknownOnUnexpectedResponse() {
        LoginResponseAction action = flow.mapResponse("unexpected");

        assertEquals(LoginResponseAction.Kind.UNKNOWN, action.kind());
        assertNull(action.user());
        assertNotNull(action.errorMessage());
    }
}
