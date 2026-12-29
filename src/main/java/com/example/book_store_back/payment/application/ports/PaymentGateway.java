package com.example.book_store_back.payment.application.ports;

import com.example.book_store_back.payment.application.dtos.PaymentSessionResult;
import com.example.book_store_back.payment.domain.Money;
import com.example.book_store_back.payment.domain.OrderId;

public interface PaymentGateway {
    PaymentSessionResult createSession(OrderId orderId, Money total);
}
