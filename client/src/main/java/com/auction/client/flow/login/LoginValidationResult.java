package com.auction.client.flow.login;

/**
 * Kết quả validate input login. ok() = true nghĩa là input hợp lệ.
 */
public record LoginValidationResult(boolean ok, String errorMessage) {

    public static LoginValidationResult valid() {
        return new LoginValidationResult(true, null);
    }

    public static LoginValidationResult error(String message) {
        return new LoginValidationResult(false, message);
    }
}
