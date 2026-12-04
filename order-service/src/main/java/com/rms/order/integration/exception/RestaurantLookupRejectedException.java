package com.rms.order.integration.exception;

public class RestaurantLookupRejectedException extends RuntimeException {
    public RestaurantLookupRejectedException(String message) {
        super(message);
    }
}
