package com.rms.order.service;

import com.rms.order.common.exception.OrderConflictException;
import com.rms.order.common.exception.OrderNotFoundException;
import com.rms.order.common.exception.BillNotFoundException;
import com.rms.order.messaging.BusinessEventPublisher;
import com.rms.order.model.Bill;
import com.rms.order.model.BillStatus;
import com.rms.order.model.OrderEntity;
import com.rms.order.model.OrderItem;
import com.rms.order.model.OrderStatus;
import com.rms.order.model.PaymentMethod;
import com.rms.order.repo.BillRepository;
import com.rms.order.repo.OrderItemRepository;
import com.rms.order.repo.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BillService {
    private final BillRepository billRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final BusinessEventPublisher eventPublisher;

    public BillService(
            BillRepository billRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            BusinessEventPublisher eventPublisher
    ) {
        this.billRepository = billRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<Bill> getAll() {
        return billRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Bill getByOrder(Long orderId) {
        return billRepository.findByOrderId(orderId)
                .orElseThrow(() -> new BillNotFoundException(orderId));
    }

    @Transactional(readOnly = true)
    public Bill getById(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new BillNotFoundException(id));
    }

    @Transactional
    public Bill createAndPay(Long orderId, PaymentMethod paymentMethod) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new OrderConflictException("Order is not open");
        }
        if (billRepository.existsByOrderId(orderId)) {
            throw new OrderConflictException("Bill already exists");
        }

        BigDecimal total = orderItemRepository.findByOrderId(orderId).stream()
                .map(item -> item.getPriceAtOrder().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Bill bill = new Bill();
        bill.setOrderId(orderId);
        bill.setTotalAmount(total);
        bill.setStatus(BillStatus.PENDING);
        Bill saved = billRepository.save(bill);
        return pay(saved, order, paymentMethod);
    }

    @Transactional
    public Bill pay(Long id, PaymentMethod paymentMethod) {
        Bill bill = billRepository.findById(id)
                .orElseThrow(() -> new OrderConflictException("Bill not found: " + id));
        OrderEntity order = orderRepository.findById(bill.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(bill.getOrderId()));
        return pay(bill, order, paymentMethod);
    }

    private Bill pay(Bill bill, OrderEntity order, PaymentMethod paymentMethod) {
        if (bill.getStatus() != BillStatus.PENDING) {
            throw new OrderConflictException("Bill is already paid");
        }
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new OrderConflictException("Order is not open");
        }

        LocalDateTime paymentTime = LocalDateTime.now();
        bill.setPaymentMethod(paymentMethod);
        bill.setPaymentTime(paymentTime);
        bill.setStatus(BillStatus.PAID);
        order.setStatus(OrderStatus.CLOSED);
        orderRepository.save(order);
        Bill paid = billRepository.save(bill);
        eventPublisher.publish(
                "BILL_PAID",
                paid.getId(),
                java.util.Map.of(
                        "billId", paid.getId(),
                        "orderId", order.getId(),
                        "amount", paid.getTotalAmount().toPlainString(),
                        "paymentMethod", paymentMethod.name(),
                        "paymentTime", paymentTime.toString()
                )
        );
        return paid;
    }
}
