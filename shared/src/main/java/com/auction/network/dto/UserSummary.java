package com.auction.network.dto;

import java.io.Serializable;

public record UserSummary(Long id, String username, String email, String role, boolean banned) implements Serializable {
}
