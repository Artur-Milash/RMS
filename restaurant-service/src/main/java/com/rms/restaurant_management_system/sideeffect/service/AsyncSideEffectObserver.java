package com.rms.restaurant_management_system.sideeffect.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@Component
public class AsyncSideEffectObserver {

    private static final Logger log = LoggerFactory.getLogger(AsyncSideEffectObserver.class);

    private final long timeoutSeconds;

    public AsyncSideEffectObserver(
            @Value("${app.side-effects.timeout-seconds:30}") long timeoutSeconds) {
        if (timeoutSeconds <= 0) {
            throw new IllegalArgumentException("Side-effect timeout must be greater than zero");
        }
        this.timeoutSeconds = timeoutSeconds;
    }

    public void observe(String operation, CompletableFuture<?> future) {
        future.orTimeout(timeoutSeconds, TimeUnit.SECONDS)
                .handle((result, failure) -> {
                    if (failure != null) {
                        Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                                ? failure.getCause()
                                : failure;
                        log.error("Asynchronous side effect {} failed or timed out", operation, cause);
                    } else {
                        log.info("Asynchronous side effect {} completed: {}", operation, result);
                    }
                    return null;
                });
    }
}
