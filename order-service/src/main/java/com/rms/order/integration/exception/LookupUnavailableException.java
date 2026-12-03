package com.rms.order.integration.exception;

public class LookupUnavailableException extends RuntimeException {
    public LookupUnavailableException(String message) {
        super(message);
    }
}
