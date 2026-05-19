package com.auction.network.dto;

import java.io.Serializable;
import java.util.List;

public record GetUsersResponse(List<UserSummary> users) implements Serializable {
}
