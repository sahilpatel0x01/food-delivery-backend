package com.sahil.fooddelivery.entity;

/**
 * Lifecycle states a food order moves through.
 */
public enum OrderStatus {
    PLACED,
    ACCEPTED,
    PREPARING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED
}
