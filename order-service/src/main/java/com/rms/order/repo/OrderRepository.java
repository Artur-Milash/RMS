package com.rms.order.repo;

import com.rms.order.model.OrderEntity;
import com.rms.order.model.OrderStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    List<OrderEntity> findByStatus(OrderStatus status);
    List<OrderEntity> findByWaiterId(Long waiterId);
    List<OrderEntity> findByTableIdAndStatus(Long tableId, OrderStatus status);
}
