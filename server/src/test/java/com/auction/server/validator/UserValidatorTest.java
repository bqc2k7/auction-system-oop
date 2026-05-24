package com.auction.server.validator;

import com.auction.exception.ValidationException;
import com.auction.model.Bidder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserValidatorTest {

    @Test
    void testValidateRegisterAcceptsValidUser() {
        assertDoesNotThrow(() -> UserValidator.validateRegister(
                new Bidder("validuser", "secret1", "u@example.com", "HN")
        ));
    }

    @Test
    void testValidateRegisterRejectsNullUser() {
        assertThrows(ValidationException.class, () -> UserValidator.validateRegister(null));
    }

    @Test
    void testValidateLoginRejectsBlankUsername() {
        assertThrows(ValidationException.class, () -> UserValidator.validateLogin(" ", "secret1"));
    }

    @Test
    void testValidateLoginRejectsBlankPassword() {
        assertThrows(ValidationException.class, () -> UserValidator.validateLogin("user", ""));
    }

    @Test
    void testValidateLoginAcceptsValidCredentials() {
        assertDoesNotThrow(() -> UserValidator.validateLogin("user", "secret1"));
    }

    @Test
    void testValidateUpdateRejectsNullId() {
        assertThrows(ValidationException.class,
                () -> UserValidator.validateUpdate(null, "name", "secret1", "e@x.com", "HN"));
    }

    @Test
    void testValidateUpdateRejectsBlankName() {
        assertThrows(ValidationException.class,
                () -> UserValidator.validateUpdate(1L, " ", "secret1", "e@x.com", "HN"));
    }

    @Test
    void testValidateUpdateRejectsBlankAddress() {
        assertThrows(ValidationException.class,
                () -> UserValidator.validateUpdate(1L, "name", "secret1", "e@x.com", " "));
    }

    @Test
    void testValidateUpdateAcceptsValidInput() {
        assertDoesNotThrow(() -> UserValidator.validateUpdate(1L, "name", "secret1", "e@x.com", "HN"));
    }

    @Test
    void testValidateUsernameRejectsBlank() {
        assertThrows(ValidationException.class, () -> UserValidator.validateUsername(""));
    }

    @Test
    void testValidateUsernameRejectsTooShort() {
        assertThrows(ValidationException.class, () -> UserValidator.validateUsername("ab"));
    }

    @Test
    void testValidateUsernameAcceptsMinLength() {
        assertDoesNotThrow(() -> UserValidator.validateUsername("abc"));
    }

    @Test
    void testValidatePasswordRejectsNull() {
        assertThrows(ValidationException.class, () -> UserValidator.validatePassword(null));
    }

    @Test
    void testValidatePasswordRejectsTooShort() {
        assertThrows(ValidationException.class, () -> UserValidator.validatePassword("12345"));
    }

    @Test
    void testValidatePasswordAcceptsMinLength() {
        assertDoesNotThrow(() -> UserValidator.validatePassword("123456"));
    }

    @Test
    void testValidateEmailRejectsNull() {
        assertThrows(ValidationException.class, () -> UserValidator.validateEmail(null));
    }

    @Test
    void testValidateEmailRejectsMissingAtSign() {
        assertThrows(ValidationException.class, () -> UserValidator.validateEmail("invalid.mail"));
    }

    @Test
    void testValidateEmailAcceptsSimpleEmail() {
        assertDoesNotThrow(() -> UserValidator.validateEmail("ok@example.com"));
    }
}
