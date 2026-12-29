package com.example.book_store_back.payment.infrastructure.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.book_store_back.payment.application.dtos.CreatePaymentCommand;
import com.example.book_store_back.payment.application.dtos.PaymentSessionResult;
import com.example.book_store_back.payment.application.usecases.CreatePaymentSessionUseCase;
import com.example.book_store_back.payment.infrastructure.api.dto.CreatePaymentWebRequest;
import com.example.book_store_back.payment.infrastructure.api.dto.PaymentSessionWebResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentSessionController {

        private final CreatePaymentSessionUseCase createPaymentSessionUseCase;

        public PaymentSessionController(CreatePaymentSessionUseCase createPaymentSessionUseCase) {
                this.createPaymentSessionUseCase = createPaymentSessionUseCase;
        }

        @PostMapping("/create-session")
        public ResponseEntity<PaymentSessionWebResponse> createSession(
                        @Valid @RequestBody CreatePaymentWebRequest webRequest) {

                CreatePaymentCommand command = new CreatePaymentCommand(webRequest.orderId());

                PaymentSessionResult result = createPaymentSessionUseCase.execute(command);

                // 3. Mapear el Resultado (Application) a la Respuesta Web (Infra)
                PaymentSessionWebResponse webResponse = new PaymentSessionWebResponse(
                                result.sessionId(),
                                result.url());

                return ResponseEntity.ok(webResponse);
        }
}