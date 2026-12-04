package com.rms.order.integration.resilience;

import com.rms.order.integration.exception.LookupUnavailableException;
import com.rms.order.integration.exception.RestaurantLookupRejectedException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import com.rms.order.integration.port.PriceLookup;
import com.rms.order.integration.port.TableLookup;
import com.rms.order.integration.port.UserLookup;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Primary
public class ResilientRestaurantLookup implements TableLookup, UserLookup, PriceLookup {
    private final ObjectProvider<TableLookup> tableLookups;
    private final ObjectProvider<UserLookup> userLookups;
    private final ObjectProvider<PriceLookup> priceLookups;

    public ResilientRestaurantLookup(
            ObjectProvider<TableLookup> tableLookups,
            ObjectProvider<UserLookup> userLookups,
            ObjectProvider<PriceLookup> priceLookups
    ) {
        this.tableLookups = tableLookups;
        this.userLookups = userLookups;
        this.priceLookups = priceLookups;
    }

    @Override
    @Retry(name = "restaurantLookup")
    @CircuitBreaker(name = "restaurantLookup", fallbackMethod = "fallbackTable")
    public Optional<TableView> findTable(Long id) {
        return tableDelegate().findTable(id);
    }

    @Override
    @Retry(name = "restaurantLookup")
    @CircuitBreaker(name = "restaurantLookup", fallbackMethod = "fallbackUser")
    public Optional<UserView> findUser(Long id) {
        return userDelegate().findUser(id);
    }

    @Override
    @Retry(name = "restaurantLookup")
    @CircuitBreaker(name = "restaurantLookup", fallbackMethod = "fallbackUser")
    public Optional<UserView> findCurrentUser(String accessToken) {
        return userDelegate().findCurrentUser(accessToken);
    }

    @Override
    @Retry(name = "restaurantLookup")
    @CircuitBreaker(name = "restaurantLookup", fallbackMethod = "fallbackPrice")
    public Optional<PriceView> findMenuItemPrice(Long id) {
        return priceDelegate().findMenuItemPrice(id);
    }

    public Optional<TableView> fallbackTable(Long id, Throwable throwable) {
        throw rejected(throwable);
    }

    public Optional<UserView> fallbackUser(Long id, Throwable throwable) {
        throw rejected(throwable);
    }

    public Optional<UserView> fallbackUser(String accessToken, Throwable throwable) {
        throw rejected(throwable);
    }

    public Optional<PriceView> fallbackPrice(Long id, Throwable throwable) {
        throw rejected(throwable);
    }

    private RestaurantLookupRejectedException rejected(Throwable throwable) {
        if (throwable instanceof CallNotPermittedException) {
            return new RestaurantLookupRejectedException(
                    "Restaurant lookup was rejected because the circuit breaker is open."
            );
        }
        if (throwable instanceof RuntimeException runtimeException) {
            throw runtimeException;
        }
        if (throwable instanceof Error error) {
            throw error;
        }
        throw new IllegalStateException("Restaurant lookup failed unexpectedly", throwable);
    }

    private TableLookup tableDelegate() {
        return tableLookups.orderedStream()
                .filter(candidate -> !(candidate instanceof ResilientRestaurantLookup))
                .findFirst()
                .orElseThrow(() -> new LookupUnavailableException("Restaurant lookup unavailable"));
    }

    private UserLookup userDelegate() {
        return userLookups.orderedStream()
                .filter(candidate -> !(candidate instanceof ResilientRestaurantLookup))
                .findFirst()
                .orElseThrow(() -> new LookupUnavailableException("Restaurant lookup unavailable"));
    }

    private PriceLookup priceDelegate() {
        return priceLookups.orderedStream()
                .filter(candidate -> !(candidate instanceof ResilientRestaurantLookup))
                .findFirst()
                .orElseThrow(() -> new LookupUnavailableException("Restaurant lookup unavailable"));
    }
}
