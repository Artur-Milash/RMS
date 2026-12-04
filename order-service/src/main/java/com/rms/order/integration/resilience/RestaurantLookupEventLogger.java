package com.rms.order.integration.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class RestaurantLookupEventLogger {
    private static final Logger log = LoggerFactory.getLogger(RestaurantLookupEventLogger.class);
    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public RestaurantLookupEventLogger(RetryRegistry retryRegistry, CircuitBreakerRegistry circuitBreakerRegistry) {
        this.retryRegistry = retryRegistry;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    @PostConstruct
    public void registerListeners() {
        Retry retry = retryRegistry.retry("restaurantLookup");
        retry.getEventPublisher().onRetry(event ->
                log.warn("Restaurant lookup retry attempt {} of {}",
                        event.getNumberOfRetryAttempts(), event.getLastThrowable().toString()));

        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker("restaurantLookup");
        circuitBreaker.getEventPublisher().onStateTransition(event ->
                log.warn("Restaurant lookup circuit breaker transitioned from {} to {}",
                        event.getStateTransition().getFromState(),
                        event.getStateTransition().getToState()));
    }
}
