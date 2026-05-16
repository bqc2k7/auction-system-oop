package com.auction.network.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public class UpdateAuctionRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long auctionId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final double minStep;

    public UpdateAuctionRequest(Long auctionId, LocalDateTime startTime, LocalDateTime endTime, double minStep) {
        this.auctionId = auctionId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.minStep = minStep;
    }

    public Long getAuctionId() {
        return auctionId;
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
