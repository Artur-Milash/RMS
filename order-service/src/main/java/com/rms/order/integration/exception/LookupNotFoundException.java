package com.rms.order.integration.exception;

public class LookupNotFoundException extends RuntimeException {
    public LookupNotFoundException(String message) {
        super(message);
    }
}
