package com.sahil.fooddelivery.dto;

import jakarta.validation.constraints.NotBlank;

public record PlaceOrderRequest(
        @NotBlank(message = "deliveryAddress is required")
        String deliveryAddress
) {
}
