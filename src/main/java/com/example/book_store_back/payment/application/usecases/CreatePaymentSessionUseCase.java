package com.example.book_store_back.payment.application.usecases;

import com.example.book_store_back.payment.application.dtos.CreatePaymentCommand;
import com.example.book_store_back.payment.application.dtos.PaymentSessionResult;

public interface CreatePaymentSessionUseCase {
    public PaymentSessionResult execute(CreatePaymentCommand command);
}
