package com.example.book_store_back.inventory.infrastructure.persistence.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.book_store_back.inventory.infrastructure.persistence.entity.InventoryItemEntity;

public interface InventoryRepositorySpring extends JpaRepository<InventoryItemEntity, String> {
    
    boolean existsByProductId(String productId);

    Optional<InventoryItemEntity> findByProductId(String productId);

    List<InventoryItemEntity> findAll();
    @Query("""
            SELECT DISTINCT i
            FROM InventoryItemEntity i
            JOIN i.activeReservations r
            WHERE LOWER(r.orderId) = LOWER(:orderId)
            """)
    List<InventoryItemEntity> findAllByReservationOrderIdIgnoreCase(@Param("orderId") String orderId);

}
