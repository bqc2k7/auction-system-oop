package com.auction.client.controller.dashboard.viewmodel;

import com.auction.model.Item;
import java.util.List;
import java.util.Set;

public record SellerItemsViewModel(
        List<Item> ownedItems,
        Set<Long> assignedItemIds
) {
}
