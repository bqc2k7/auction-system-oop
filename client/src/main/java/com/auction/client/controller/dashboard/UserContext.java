package com.auction.client.controller.dashboard;

import com.auction.model.User;

public record UserContext(String username, String role, User currentUser) {
}
