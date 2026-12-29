package com.example.book_store_back.inventory.infrastructure.events.listener;


import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import com.example.book_store_back.inventory.application.usescases.CreateReservationUseCase;
import com.example.book_store_back.shared.domain.events.OrderCreatedEvent;

@Component
public class OrderCreatedEventListener {
    private final CreateReservationUseCase createReservationUseCase;

    public OrderCreatedEventListener(CreateReservationUseCase createReservationUseCase){
        this.createReservationUseCase = createReservationUseCase;
    }

    // Al ser un EventListener normal, se ejecuta en la MISMA transacción de la creación de la orden.
    // Si la reserva falla, toda la creación de la orden hace Rollback.
    @EventListener 
    public void onCreatedReservation(OrderCreatedEvent event){
        System.out.println("📥 [INVENTARIO] Escuchó la orden " + event.orderId() + ". Iniciando reserva...");
        createReservationUseCase.execute(event);
    }
}