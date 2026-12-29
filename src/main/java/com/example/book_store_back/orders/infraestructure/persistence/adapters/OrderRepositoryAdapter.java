package com.example.book_store_back.orders.infraestructure.persistence.adapters;

import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.example.book_store_back.orders.application.ports.OrderRepository;
import com.example.book_store_back.orders.domain.Order;
import com.example.book_store_back.orders.domain.OrderId;
import com.example.book_store_back.orders.infraestructure.persistence.entity.OrderEntity;
import com.example.book_store_back.orders.infraestructure.persistence.jpa.OderRepositotySpring;
import com.example.book_store_back.orders.infraestructure.persistence.mappers.OrderMapper;
@Repository 
public class OrderRepositoryAdapter implements OrderRepository {

    private final OderRepositotySpring oderRepositotySpring;

    public OrderRepositoryAdapter(OderRepositotySpring oderRepositotySpring) {
        this.oderRepositotySpring = oderRepositotySpring;
    }

@Override
    @Transactional
    public void save(Order order) {
        OrderEntity entity = OrderMapper.toEntity(order);
        oderRepositotySpring.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(OrderId id) {
        return oderRepositotySpring.findByIdWithItems(id.value())
                .map(OrderMapper::toDomain);
    }
}
