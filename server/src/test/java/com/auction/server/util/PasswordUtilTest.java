package com.auction.server.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordUtilTest {
    @Test
    void hashPasswordReturnsStableSha256Hex() {
        String hash = PasswordUtil.hashPassword("secret");

        assertEquals(
            "2bb80d537b1da3e38bd30361aa855686bde0eacd71" +
                "62fef6a25fe97bf527a25b",
            hash
        );
        assertEquals(64, hash.length());
    }

    @Test
    void hashPasswordDistinguishesDifferentPasswords() {
        assertNotEquals(
            PasswordUtil.hashPassword("secret"),
            PasswordUtil.hashPassword("other")
        );
    }

    @Test
    void hashPasswordRejectsNullPassword() {
        assertThrows(
            NullPointerException.class,
            () -> PasswordUtil.hashPassword(null)
        );
    }
}
