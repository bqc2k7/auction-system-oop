package com.auction.network.dto;

import com.auction.model.User;
import java.io.Serializable;

public record LoginResponse(User user) implements Serializable {
    private static final long serialVersionUID = 1L;
}
