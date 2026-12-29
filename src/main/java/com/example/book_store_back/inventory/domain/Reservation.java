package com.example.book_store_back.inventory.domain;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record Reservation(
        Long id,
        OrderId orderId,
        UUID inventoryItemId,
        Quantity quantity,
        LocalDateTime expiresAt
) {
    public Reservation {
        Objects.requireNonNull(orderId, "orderId es obligatorio");
        Objects.requireNonNull(inventoryItemId, "inventoryItemId es obligatorio");
        Objects.requireNonNull(quantity, "quantity es obligatorio");
        Objects.requireNonNull(expiresAt, "expiresAt es obligatorio");
    }

    public boolean isExpired(LocalDateTime currentTime) {
        return currentTime.isAfter(expiresAt);
    }
}