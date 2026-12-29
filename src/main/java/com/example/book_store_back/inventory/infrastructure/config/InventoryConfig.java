package com.example.book_store_back.inventory.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.example.book_store_back.inventory.application.dtos.reservation.CommitReservationCommand;
import com.example.book_store_back.inventory.application.ports.InventoryRepository;
import com.example.book_store_back.inventory.application.usescases.AddStockInteractor;
import com.example.book_store_back.inventory.application.usescases.AddStockUseCase;
import com.example.book_store_back.inventory.application.usescases.CommitReservationInteractor;
import com.example.book_store_back.inventory.application.usescases.CommitReservationUseCase;
import com.example.book_store_back.inventory.application.usescases.CreateInventoryItemInteractor;
import com.example.book_store_back.inventory.application.usescases.CreateInventoryItemUseCase;
import com.example.book_store_back.inventory.application.usescases.CreateReservationInteractor;
import com.example.book_store_back.inventory.application.usescases.CreateReservationUseCase;
import com.example.book_store_back.inventory.application.usescases.GetInventoryItemsPageInteractor;
import com.example.book_store_back.inventory.application.usescases.GetInventoryItemsPageUseCase;
import com.example.book_store_back.inventory.application.usescases.RemoveStockInteractor;
import com.example.book_store_back.inventory.application.usescases.RemoveStockUseCase;
import com.example.book_store_back.shared.application.ports.DomainEventPublisher;

@Configuration
public class InventoryConfig {

    @Bean
    public AddStockUseCase addStockUseCase(InventoryRepository inventoryRepository) {
        return new AddStockInteractor(inventoryRepository);
    }

    @Bean
    public CreateInventoryItemUseCase createInventoryItemUseCase(InventoryRepository inventoryRepository) {
        return new CreateInventoryItemInteractor(inventoryRepository);
    }

    @Bean
    public GetInventoryItemsPageUseCase getInventoryItemsPageUseCase(InventoryRepository inventoryRepository) {
        return new GetInventoryItemsPageInteractor(inventoryRepository);
    }

    @Bean
    public RemoveStockUseCase removeStockUseCase(InventoryRepository inventoryRepository) {
        return new RemoveStockInteractor(inventoryRepository);
    }

    @Bean
    public CreateReservationUseCase createReservationUseCase(
            InventoryRepository inventoryRepository,
            // Spring lee el valor del properties. Si no existe, usa 15 por defecto.
            @Value("${app.inventory.reservation-minutes:15}") int reservationMinutes,
            DomainEventPublisher domainEventPublisher) {
        return new CreateReservationInteractor(inventoryRepository, reservationMinutes,domainEventPublisher);
    }

    @Bean
    public CommitReservationUseCase CommitReservationUseCase(
            InventoryRepository inventoryRepository) {
        return new CommitReservationInteractor(inventoryRepository);
    }


}
