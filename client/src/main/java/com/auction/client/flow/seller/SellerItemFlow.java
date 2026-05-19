package com.auction.client.flow.seller;

import com.auction.model.Art;
import com.auction.model.Electronics;
import com.auction.model.Item;
import com.auction.model.Vehicle;
import com.auction.network.dto.UpdateItemRequest;

public class SellerItemFlow {

    public SellerItemSaveDecision validateSaveInput(
            Item selectedItem,
            boolean locked,
            String type,
            String name,
            String description,
            String priceText
    ) {
        if (selectedItem == null || locked) {
            return SellerItemSaveDecision.invalid(null);
        }
        double price;
        try {
            price = Double.parseDouble(priceText.trim());
        } catch (NumberFormatException e) {
            return SellerItemSaveDecision.invalid("Giá khởi điểm phải là số lớn hơn 0.");
        }
        if (price <= 0) {
            return SellerItemSaveDecision.invalid("Giá khởi điểm phải là số lớn hơn 0.");
        }
        if (type == null || name == null || name.trim().isBlank()) {
            return SellerItemSaveDecision.invalid("Vui lòng nhập đủ loại và tên sản phẩm.");
        }
        return SellerItemSaveDecision.valid(new UpdateItemRequest(
                selectedItem.getId(),
                type,
                name.trim(),
                description,
                price
        ));
    }

    public Item buildUpdatedItem(UpdateItemRequest request, Long ownerId) {
        return switch (request.getType().toUpperCase()) {
            case "ART" -> new Art(
                    request.getItemId(), request.getName(), request.getDescription(),
                    request.getStartingPrice(), ownerId
            );
            case "VEHICLE" -> new Vehicle(
                    request.getItemId(), request.getName(), request.getDescription(),
                    request.getStartingPrice(), ownerId
            );
            default -> new Electronics(
                    request.getItemId(), request.getName(), request.getDescription(),
                    request.getStartingPrice(), ownerId
            );
        };
    }
}
