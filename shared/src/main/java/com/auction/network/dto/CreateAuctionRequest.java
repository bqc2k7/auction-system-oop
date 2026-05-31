package com.auction.network.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public class CreateAuctionRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long itemId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final double minStep;

    public CreateAuctionRequest(Long itemId, LocalDateTime startTime, LocalDateTime endTime, double minStep) {
        this.itemId = itemId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.minStep = minStep;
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

    public double getMinStep() {
        return minStep;
    }
}
