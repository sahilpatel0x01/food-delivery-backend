package com.sahil.fooddelivery.dto;

import com.sahil.fooddelivery.entity.Restaurant;

public record RestaurantResponse(
        Long id,
        String name,
        String cuisine,
        String address,
        String phone,
        boolean open
) {
    public static RestaurantResponse from(Restaurant r) {
        return new RestaurantResponse(r.getId(), r.getName(), r.getCuisine(),
                r.getAddress(), r.getPhone(), r.isOpen());
    }
}
