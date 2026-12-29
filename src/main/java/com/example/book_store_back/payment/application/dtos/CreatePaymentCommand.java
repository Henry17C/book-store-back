package com.example.book_store_back.payment.application.dtos;

public record CreatePaymentCommand(String rawOrderId) {
    public CreatePaymentCommand {
        if (rawOrderId == null || rawOrderId.isBlank()) {
            throw new IllegalArgumentException("El orderId no puede estar vacío");
        }
    }
}