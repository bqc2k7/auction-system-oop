package com.auction.network.dto;

import java.io.Serializable;

public class BanUserRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final boolean ban; // true to ban, false to unban

    public BanUserRequest(Long userId, boolean ban) {
        this.userId = userId;
        this.ban = ban;
    }

    public Long getUserId() {
        return userId;
    }

    public boolean isBan() {
        return ban;
    }
}
