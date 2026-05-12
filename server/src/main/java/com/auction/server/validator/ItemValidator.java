package com.auction.server.validator;

import com.auction.model.Item;

public final class ItemValidator {

    private ItemValidator() {
    }

    public static void validateAddItem(String type,
                                       String name,
                                       String description,
                                       double startingPrice) {

        validateType(type);
        validateName(name);
        validateStartingPrice(startingPrice);

        if (description == null) {
            throw new IllegalArgumentException(
                "Description must not be null"
            );
        }
    }

    public static void validateUpdate(Long id, Item item) {

        if (id == null) {
            throw new IllegalArgumentException(
                "Id must not be null"
            );
        }

        if (item == null) {
            throw new IllegalArgumentException(
                "Item must not be null"
            );
        }

        if (!id.equals(item.getId())) {
            throw new IllegalArgumentException(
                "Item ID mismatch"
            );
        }

        validateName(item.getName());
        validateStartingPrice(item.getStartingPrice());
    }

    public static void validateDelete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException(
                "Id must not be null"
            );
        }
    }

    public static void validateType(String type) {

        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                "Phải phân loại sản phẩm!"
            );
        }

        switch (type.toUpperCase()) {
            case "ART":
            case "ELECTRONICS":
            case "VEHICLE":
                break;

            default:
                throw new IllegalArgumentException(
                    "Loại sản phẩm không hợp lệ: " + type
                );
        }
    }

    public static void validateName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                "Tên sản phẩm không được để trống!"
            );
        }
    }

    public static void validateStartingPrice(double price) {

        if (price <= 0) {
            throw new IllegalArgumentException(
                "Giá khởi điểm phải lớn hơn 0!"
            );
        }
    }
}
