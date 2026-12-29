package com.example.book_store_back.orders.infraestructure.persistence.jpa;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.book_store_back.orders.infraestructure.persistence.entity.OrderEntity;

public interface OderRepositotySpring extends JpaRepository<OrderEntity, UUID> {

    @Query("SELECT o FROM orders o LEFT JOIN FETCH o.items WHERE o.id = :id")
    Optional<OrderEntity> findByIdWithItems(@Param("id") UUID id);
}
