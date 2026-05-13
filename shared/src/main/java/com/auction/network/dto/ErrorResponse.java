package com.auction.network.dto;

import java.io.Serializable;

public record ErrorResponse(String message) implements Serializable {
    private static final long serialVersionUID = 1L;
}
