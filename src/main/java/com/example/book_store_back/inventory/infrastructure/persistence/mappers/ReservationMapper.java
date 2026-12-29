package com.example.book_store_back.inventory.infrastructure.persistence.mappers;

import java.util.Objects;
import java.util.UUID;

import com.example.book_store_back.inventory.domain.OrderId;
import com.example.book_store_back.inventory.domain.Quantity;
import com.example.book_store_back.inventory.domain.Reservation;
import com.example.book_store_back.inventory.infrastructure.persistence.entity.InventoryItemEntity;
import com.example.book_store_back.inventory.infrastructure.persistence.entity.ReservationEntity;

public class ReservationMapper {

    public static Reservation toDomain(ReservationEntity entity) {
        Objects.requireNonNull(entity, "ReservationEntity no puede ser nulo");

        UUID inventoryItemId = resolveInventoryItemId(entity);
        String normalizedOrderId = entity.getOrderId() != null
                ? entity.getOrderId().trim().toLowerCase()
                : null;

        return new Reservation(
                entity.getId(),
                new OrderId(normalizedOrderId),
                inventoryItemId,
                new Quantity(entity.getQuantity()),
                entity.getExpiresAt()
        );
    }

    public static ReservationEntity toEntity(Reservation domain, InventoryItemEntity parent) {
        Objects.requireNonNull(domain, "Reservation no puede ser nulo");
        Objects.requireNonNull(parent, "InventoryItemEntity parent no puede ser nulo");

        ReservationEntity entity = new ReservationEntity(
                parent,
                domain.orderId().value().trim().toLowerCase(),
                domain.quantity().value(),
                domain.expiresAt()
        );

        // Si ya existe en BD, conserva el ID para evitar duplicados en merge/update
        if (domain.id() != null) {
            entity.setId(domain.id());
        }

        return entity;
    }

    private static UUID resolveInventoryItemId(ReservationEntity entity) {
        if (entity.getInventoryItem() != null && entity.getInventoryItem().getId() != null) {
            return UUID.fromString(entity.getInventoryItem().getId().trim());
        }
        throw new IllegalStateException("La reserva " + entity.getId() + " no tiene InventoryItem asociado");
    }
}