package com.auction.client.flow.login;

import com.auction.model.User;

/**
 * Action controller phải thực hiện sau khi nhận phản hồi từ server.
 * Controller không cần biết kiểu response cụ thể — chỉ cần biết kind() là gì.
 */
public record LoginResponseAction(Kind kind, User user, String errorMessage) {

    public enum Kind {
        SUCCESS, ERROR, UNKNOWN
    }

    public static LoginResponseAction success(User user) {
        return new LoginResponseAction(Kind.SUCCESS, user, null);
    }

    public static LoginResponseAction error(String message) {
        return new LoginResponseAction(Kind.ERROR, null, message);
    }

    public static LoginResponseAction unknown(String message) {
        return new LoginResponseAction(Kind.UNKNOWN, null, message);
    }
}
