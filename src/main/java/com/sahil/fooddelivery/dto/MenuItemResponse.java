package com.sahil.fooddelivery.dto;

import com.sahil.fooddelivery.entity.MenuItem;

import java.math.BigDecimal;

public record MenuItemResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        boolean available,
        Long restaurantId
) {
    public static MenuItemResponse from(MenuItem m) {
        return new MenuItemResponse(m.getId(), m.getName(), m.getDescription(),
                m.getPrice(), m.isAvailable(), m.getRestaurant().getId());
    }
}
