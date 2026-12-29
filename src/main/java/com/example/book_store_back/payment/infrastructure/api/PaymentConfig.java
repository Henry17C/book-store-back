package com.example.book_store_back.payment.infrastructure.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.book_store_back.payment.application.ports.FetchOrderInfo;
import com.example.book_store_back.payment.application.ports.PaymentGateway;
import com.example.book_store_back.payment.application.ports.PaymentRepository;
import com.example.book_store_back.payment.application.usecases.CreatePaymentSessionInteractor;
import com.example.book_store_back.payment.application.usecases.CreatePaymentSessionUseCase;
import com.example.book_store_back.payment.application.usecases.ProcessFailedPaymentInteractor;
import com.example.book_store_back.payment.application.usecases.ProcessFailedPaymentUseCase;
import com.example.book_store_back.payment.application.usecases.ProcessSuccessfulPaymentInteractor;
import com.example.book_store_back.payment.application.usecases.ProcessSuccessfulPaymentUseCase;

@Configuration
public class PaymentConfig {

    @Bean
    public CreatePaymentSessionUseCase createPaymentIntentUseCase(FetchOrderInfo fetchOrderInfoPort,
            PaymentGateway paymentGatewayPort,
            PaymentRepository paymentRepositoryPort) {

        return new CreatePaymentSessionInteractor(fetchOrderInfoPort, paymentGatewayPort, paymentRepositoryPort);

    }

    @Bean
    public ProcessSuccessfulPaymentUseCase processSuccessfulPaymentUseCase(
        PaymentRepository paymentRepository) {
        return new ProcessSuccessfulPaymentInteractor(paymentRepository);
    }

    @Bean
    public ProcessFailedPaymentUseCase processFailedPaymentUseCase(
            PaymentRepository paymentRepository) {
        return new ProcessFailedPaymentInteractor(paymentRepository);
    }

}
