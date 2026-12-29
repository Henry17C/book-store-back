package com.example.book_store_back.inventory.application.usescases;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import com.example.book_store_back.inventory.application.dtos.reservation.CommitReservationCommand;
import com.example.book_store_back.inventory.application.ports.InventoryRepository;
import com.example.book_store_back.inventory.domain.InventoryItem;
import com.example.book_store_back.inventory.domain.OrderId;

public class CommitReservationInteractor implements CommitReservationUseCase {

    private final InventoryRepository inventoryRepository;

    public CommitReservationInteractor(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    @Transactional
    public void execute(CommitReservationCommand command) {
        if (command == null || command.orderId() == null) {
            return;
        }

        OrderId orderId = new OrderId(command.orderId().toString());
        List<InventoryItem> itemsWithReservation = inventoryRepository.findAllByReservationOrderId(orderId);

        if (itemsWithReservation.isEmpty()) {
            return;
        }

        for (InventoryItem item : itemsWithReservation) {
            item.confirmReservationAndRemoveStock(orderId);
            inventoryRepository.save(item);
        }
    }
}