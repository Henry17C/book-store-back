package com.example.book_store_back.payment.application.usecases;

import java.util.UUID;

import com.example.book_store_back.payment.application.dtos.CreatePaymentCommand;
import com.example.book_store_back.payment.application.dtos.PaymentSessionResult;
import com.example.book_store_back.payment.application.ports.FetchOrderInfo;
import com.example.book_store_back.payment.application.ports.PaymentGateway;
import com.example.book_store_back.payment.application.ports.PaymentRepository;
import com.example.book_store_back.payment.domain.GatewayTransactionId;
import com.example.book_store_back.payment.domain.Money;
import com.example.book_store_back.payment.domain.OrderId;
import com.example.book_store_back.payment.domain.Payment;

public class CreatePaymentSessionInteractor implements CreatePaymentSessionUseCase {

    private final FetchOrderInfo fetchOrderInfoPort;
    private final PaymentGateway paymentGatewayPort;
    private final PaymentRepository paymentRepositoryPort;

    public CreatePaymentSessionInteractor(
            FetchOrderInfo fetchOrderInfoPort,
            PaymentGateway paymentGatewayPort,
            PaymentRepository paymentRepositoryPort) {
        this.fetchOrderInfoPort = fetchOrderInfoPort;
        this.paymentGatewayPort = paymentGatewayPort;
        this.paymentRepositoryPort = paymentRepositoryPort;
    }

    @Override
    public PaymentSessionResult execute(CreatePaymentCommand command) {
        OrderId orderId = new OrderId(UUID.fromString(command.rawOrderId()));
        // 1. Obter el VO Money usando el adaptador
        Money total = fetchOrderInfoPort.getOrderTotal(orderId);

        // 2. Stripe genera la URL y el ID basándose en ese Money
        PaymentSessionResult sessionDto = paymentGatewayPort.createSession(orderId, total);

        // 4 . Crear la entidad de Dominio usando los Value Objects
        GatewayTransactionId gatewayId = new GatewayTransactionId(sessionDto.sessionId());

        // 5. Crear la entidad de negocio (PENDING)
        Payment payment = Payment.create(orderId, total, gatewayId);

        // 6. Guardar en BD
        paymentRepositoryPort.save(payment);

        return sessionDto;
    }
}