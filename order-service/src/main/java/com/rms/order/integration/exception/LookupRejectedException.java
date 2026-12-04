package com.rms.order.integration.exception;

public class LookupRejectedException extends RuntimeException {
    public LookupRejectedException(String message) {
        super(message);
    }
}
