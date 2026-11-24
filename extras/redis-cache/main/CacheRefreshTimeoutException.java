package com.rms.restaurant_management_system.common.cache;

public class CacheRefreshTimeoutException extends RuntimeException {

    public CacheRefreshTimeoutException(String message) {
        super(message);
    }

    public CacheRefreshTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
