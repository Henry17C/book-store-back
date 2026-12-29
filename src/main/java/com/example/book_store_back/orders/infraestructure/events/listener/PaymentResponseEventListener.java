package com.example.book_store_back.orders.infraestructure.events.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.book_store_back.orders.application.dtos.MarkOrderAsPaidCommand;
import com.example.book_store_back.orders.application.usecases.MarkOrderAsPaidUseCase;
import com.example.book_store_back.shared.domain.events.PaymentApprovedEvent;

@Component
public class PaymentResponseEventListener {
    private final MarkOrderAsPaidUseCase markOrderAsPaidUseCase;

    public PaymentResponseEventListener(MarkOrderAsPaidUseCase markOrderAsPaidUseCase) {
        this.markOrderAsPaidUseCase = markOrderAsPaidUseCase;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onPaymentApproved(PaymentApprovedEvent event) {
        markOrderAsPaidUseCase.execute(new MarkOrderAsPaidCommand(event.orderId()));
    }
}