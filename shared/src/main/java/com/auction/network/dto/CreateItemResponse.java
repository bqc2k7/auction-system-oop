package com.auction.network.dto;

import com.auction.model.Item;
import java.io.Serializable;

public record CreateItemResponse(Item item) implements Serializable {
    private static final long serialVersionUID = 1L;
}
