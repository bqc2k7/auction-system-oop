package com.auction.network.dto;

import com.auction.model.Item;
import java.io.Serializable;
import java.util.Collection;

public record GetItemsResponse(Collection<Item> items) implements Serializable {
    private static final long serialVersionUID = 1L;
}
