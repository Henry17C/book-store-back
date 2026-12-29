package com.example.book_store_back.inventory.application.dtos.reservation;

import java.util.UUID;

public record CommitReservationCommand(UUID orderId) {
    public CommitReservationCommand {
        if (orderId == null) {
            throw new IllegalArgumentException("orderId es obligatorio");
        }
    }
}