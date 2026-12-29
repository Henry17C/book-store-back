package com.example.book_store_back.payment.infrastructure.api;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.net.Webhook;

import jakarta.servlet.http.HttpServletRequest;

import com.stripe.model.Event;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.stripe.model.checkout.Session;

import com.example.book_store_back.payment.application.dtos.ProcessSuccessfulPaymentCommand;
import com.example.book_store_back.payment.application.usecases.ProcessFailedPaymentUseCase;
import com.example.book_store_back.payment.application.usecases.ProcessSuccessfulPaymentUseCase;

@RestController
@RequestMapping("/webhooks/payments")
public class StripeWebhookController {

    private final ProcessSuccessfulPaymentUseCase processSuccessfulPaymentUseCase;
    private final String webhookSecret;
    private final ProcessFailedPaymentUseCase processFailedPaymentUseCase;

    public StripeWebhookController(
            ProcessSuccessfulPaymentUseCase processSuccessfulPaymentUseCase,
            ProcessFailedPaymentUseCase processFailedPaymentUseCase,
            @Value("${stripe.webhook.secret}") String webhookSecret) {
        this.processSuccessfulPaymentUseCase = processSuccessfulPaymentUseCase;
        this.webhookSecret = webhookSecret;
        this.processFailedPaymentUseCase = processFailedPaymentUseCase;
        String safePrefix = webhookSecret == null
                ? "null"
                : webhookSecret.substring(0, Math.min(12, webhookSecret.length()));
        System.out.println("🔑 webhookSecret prefix=" + safePrefix
                + " len=" + (webhookSecret == null ? 0 : webhookSecret.length()));
    }

@PostMapping("/stripe")
public ResponseEntity<String> handleStripeWebhook(
        HttpServletRequest request,
        @RequestHeader("Stripe-Signature") String sigHeader) throws IOException {

    byte[] rawBytes = request.getInputStream().readAllBytes();
    String payload = new String(rawBytes, StandardCharsets.UTF_8);

    Event event;
    try {
        event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
    } catch (SignatureVerificationException e) {
    String sigPreview = sigHeader == null ? "null" : sigHeader.substring(0, Math.min(40, sigHeader.length()));
    String secretPreview = webhookSecret == null ? "null" : webhookSecret.substring(0, Math.min(12, webhookSecret.length()));
    System.err.println("❌ sigPreview=" + sigPreview
            + " | secretPreview=" + secretPreview
            + " | secretLen=" + (webhookSecret == null ? 0 : webhookSecret.length())
            + " | payloadLen=" + payload.length()
            + " | msg=" + e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Firma inválida");
    }

        System.out.println("✅ Evento verificado. Tipo: " + event.getType());

        if ("checkout.session.completed".equals(event.getType())) {
            System.out.println("🔥 1. Entró al IF de session.completed");

            if (event.getDataObjectDeserializer().getObject().isPresent()) {
                Session session = (Session) event.getDataObjectDeserializer().getObject().get();
                System.out.println("🔥 2. ID de Sesión recibido: " + session.getId());
                System.out.println("🔥 3. Estado de pago recibido: " + session.getPaymentStatus());

                if ("paid".equals(session.getPaymentStatus())) {
                    System.out.println("🔥 4. Llamando al Caso de Uso...");
                    ProcessSuccessfulPaymentCommand command = new ProcessSuccessfulPaymentCommand(session.getId());
                    processSuccessfulPaymentUseCase.execute(command);
                    System.out.println("🔥 5. Caso de Uso finalizado con éxito");
                } else {
                    System.out.println("❌ El estado no es 'paid', es: " + session.getPaymentStatus());
                }
            }
        }
        return ResponseEntity.ok("Success");
    }

}