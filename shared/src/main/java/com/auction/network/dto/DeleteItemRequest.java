package com.auction.network.dto;

import java.io.Serializable;

public class DeleteItemRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long itemId;

    public DeleteItemRequest(Long itemId) {
        this.itemId = itemId;
    }

    public Long getItemId() {
        return itemId;
    }
}
