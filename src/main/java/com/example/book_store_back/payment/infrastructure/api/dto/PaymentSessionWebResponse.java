package com.example.book_store_back.payment.infrastructure.api.dto;

public record PaymentSessionWebResponse(
        String sessionId,
        String checkoutUrl) {
}