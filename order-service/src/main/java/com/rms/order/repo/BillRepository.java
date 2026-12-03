package com.rms.order.repo;

import com.rms.order.model.Bill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {
    Optional<Bill> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);
}
