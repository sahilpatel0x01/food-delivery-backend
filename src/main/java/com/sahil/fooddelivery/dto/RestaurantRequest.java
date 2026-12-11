package com.sahil.fooddelivery.dto;

import jakarta.validation.constraints.NotBlank;

public record RestaurantRequest(
        @NotBlank(message = "name is required")
        String name,

        String cuisine,

        @NotBlank(message = "address is required")
        String address,

        String phone
) {
}
