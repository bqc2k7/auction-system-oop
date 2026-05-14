package com.auction.network.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public class CreateAuctionRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long itemId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public CreateAuctionRequest(Long itemId, LocalDateTime startTime, LocalDateTime endTime) {
        this.itemId = itemId;
        this.startTime = startTime;
        this.endTime = endTime;
    }


    public Long getItemId() {
        return itemId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }
}
