package com.example.book_store_back.inventory.infrastructure.events.listener;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.book_store_back.inventory.application.dtos.reservation.CommitReservationCommand;
import com.example.book_store_back.inventory.application.usescases.CommitReservationUseCase;
import com.example.book_store_back.shared.domain.events.PaymentApprovedEvent;

@Component
public class PaymentApprovedEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentApprovedEventListener.class);

    private final CommitReservationUseCase commitReservationUseCase;

    public PaymentApprovedEventListener(CommitReservationUseCase commitReservationUseCase) {
        this.commitReservationUseCase = commitReservationUseCase;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onPaymentApproved(PaymentApprovedEvent event) {
        if (event == null || event.orderId() == null || event.orderId().isBlank()) {
            log.warn("PaymentApprovedEvent recibido sin orderId válido; se omite el commit de reserva.");
            return;
        }

        UUID orderId;
        try {
            orderId = UUID.fromString(event.orderId().trim());
        } catch (IllegalArgumentException ex) {
            log.error("orderId inválido en PaymentApprovedEvent: {}", event.orderId(), ex);
            return;
        }

        log.info("Confirmando reserva de inventario para la orden {}", orderId);
        commitReservationUseCase.execute(new CommitReservationCommand(orderId));
    }
}