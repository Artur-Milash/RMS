package com.rms.order.common.exception;

public class OrderItemNotFoundException extends RuntimeException {
    public OrderItemNotFoundException(Long id) {
        super("Order item not found: " + id);
    }
}
