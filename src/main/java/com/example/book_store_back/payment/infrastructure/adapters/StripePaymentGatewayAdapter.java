package com.example.book_store_back.payment.infrastructure.adapters;

import com.example.book_store_back.payment.application.dtos.PaymentSessionResult;
import com.example.book_store_back.payment.application.ports.PaymentGateway;
import com.example.book_store_back.payment.domain.Money;
import com.example.book_store_back.payment.domain.OrderId;
import com.stripe.Stripe;

import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class StripePaymentGatewayAdapter implements PaymentGateway {

    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    @Override
    public PaymentSessionResult createSession(OrderId orderId, Money total) {
        Stripe.apiKey = stripeSecretKey;

        // Desempaquetamos el VO Money para Stripe
        long amountInCents = total.amount().multiply(new BigDecimal("100")).longValue();
        String currency = total.currency().toLowerCase();

        try {
            SessionCreateParams params = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setSuccessUrl("http://localhost:4200/checkout/success")
                    .setCancelUrl("http://localhost:4200/checkout/cancel")
                    .putMetadata("orderId", orderId.value().toString())
                    .addLineItem(
                            SessionCreateParams.LineItem.builder()
                                    .setQuantity(1L)
                                    .setPriceData(
                                            SessionCreateParams.LineItem.PriceData.builder()
                                                    .setCurrency(currency)
                                                    .setUnitAmount(amountInCents)
                                                    .setProductData(
                                                            SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                    .setName("Orden #" + orderId.value().toString())
                                                                    .build())
                                                    .build())
                                    .build())
                    .build();

            Session session = Session.create(params);
            return new PaymentSessionResult(session.getId(), session.getUrl());

        } catch (Exception e) {
            throw new RuntimeException("Error creando sesión en Stripe", e);
        }
    }
}
