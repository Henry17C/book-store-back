package com.example.book_store_back.payment.infrastructure.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreatePaymentWebRequest(
    @NotBlank (message = "El orderId es obligatorio")
    String orderId
) {}