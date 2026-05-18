package com.auction.network.dto;

import java.io.Serializable;

public record NotificationResponse(String title, String message, boolean forceLogout) implements Serializable {
}
