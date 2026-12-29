package com.example.book_store_back.orders.infraestructure.events.listener;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.book_store_back.orders.application.dtos.CancelOrderCommand;
import com.example.book_store_back.orders.application.dtos.MarkOrderAsAwaitingPaymentCommand;
import com.example.book_store_back.orders.application.usecases.CancelOrderUseCase;
import com.example.book_store_back.orders.application.usecases.MarkOrderAsAwaitingPaymentUseCase;
import com.example.book_store_back.shared.domain.events.StockReservedEvent;
import com.example.book_store_back.shared.domain.events.StockReservedFailedEvent;

@Component
public class InventoryResponseEventListener {
    private final MarkOrderAsAwaitingPaymentUseCase markOrderAsAwaitingPaymentUseCase;
    private final CancelOrderUseCase cancelOrderUseCase;

    public InventoryResponseEventListener(
            MarkOrderAsAwaitingPaymentUseCase markOrderAsAwaitingPaymentUseCase,
            CancelOrderUseCase cancelOrderUseCase) {
        this.markOrderAsAwaitingPaymentUseCase = markOrderAsAwaitingPaymentUseCase;
        this.cancelOrderUseCase = cancelOrderUseCase;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW) // <-- 1. ABRE UNA NUEVA TRANSACCIÓN PARA LA ORDEN
    public void onReserved(StockReservedEvent event) {
        System.out.println("📦 INVENTARIO CONFIRMÓ RESERVA. Actualizando orden: " + event.orderId());

        MarkOrderAsAwaitingPaymentCommand command = new MarkOrderAsAwaitingPaymentCommand(event.orderId());
        markOrderAsAwaitingPaymentUseCase.execute(command);

        System.out.println("✅ ORDEN GUARDADA COMO RESERVADA CON ÉXITO");
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW) // <-- 2. TAMBIÉN PARA LA CANCELACIÓN
    public void onStockReservationFailed(StockReservedFailedEvent event) {
        System.out.println("❌ INVENTARIO RECHAZÓ RESERVA. Cancelando orden: " + event.orderId());

        CancelOrderCommand command = new CancelOrderCommand(event.orderId(), event.reason());
        cancelOrderUseCase.execute(command);
    }
}
