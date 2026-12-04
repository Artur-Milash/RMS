package com.rms.order.integration.grpc;

import com.rms.contract.lookup.PriceRequest;
import com.rms.contract.lookup.PriceResponse;
import com.rms.contract.lookup.RestaurantLookupServiceGrpc;
import com.rms.contract.lookup.TableRequest;
import com.rms.contract.lookup.TableResponse;
import com.rms.contract.lookup.UserRequest;
import com.rms.contract.lookup.UserResponse;
import com.rms.contract.lookup.CurrentUserRequest;
import com.rms.order.integration.config.RestaurantIntegrationProperties;
import com.rms.order.integration.exception.LookupNotFoundException;
import com.rms.order.integration.exception.LookupRejectedException;
import com.rms.order.integration.exception.LookupUnavailableException;
import com.rms.order.integration.port.PriceLookup;
import com.rms.order.integration.port.TableLookup;
import com.rms.order.integration.port.UserLookup;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name = "app.restaurant.adapter", havingValue = "GRPC")
public class GrpcRestaurantAdapter implements TableLookup, UserLookup, PriceLookup {
    private final ManagedChannel channel;
    private final RestaurantLookupServiceGrpc.RestaurantLookupServiceBlockingStub stub;
    private final long deadlineMs;

    public GrpcRestaurantAdapter(RestaurantIntegrationProperties properties) {
        this.channel = ManagedChannelBuilder
                .forAddress(properties.grpcHost(), properties.grpcPort())
                .usePlaintext()
                .build();
        this.stub = RestaurantLookupServiceGrpc.newBlockingStub(channel);
        this.deadlineMs = properties.deadlineMs();
    }

    @Override
    public Optional<TableView> findTable(Long id) {
        try {
            TableResponse response = stub
                    .withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getTable(TableRequest.newBuilder().setId(id).build());
            return Optional.of(new TableView(
                    response.getId(), response.getNumber(), response.getSeatsCount(), response.getStatus()
            ));
        } catch (StatusRuntimeException exception) {
            throw map(exception);
        }
    }

    @Override
    public Optional<UserView> findUser(Long id) {
        try {
            UserResponse response = stub
                    .withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getUser(UserRequest.newBuilder().setId(id).build());
            return Optional.of(new UserView(response.getId(), response.getRole(), response.getActive()));
        } catch (StatusRuntimeException exception) {
            throw map(exception);
        }
    }

    @Override
    public Optional<UserView> findCurrentUser(String accessToken) {
        try {
            UserResponse response = stub
                    .withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getCurrentUser(CurrentUserRequest.newBuilder()
                            .setAccessToken(accessToken)
                            .build());
            return Optional.of(new UserView(response.getId(), response.getRole(), response.getActive()));
        } catch (StatusRuntimeException exception) {
            throw map(exception);
        }
    }

    @Override
    public Optional<PriceView> findMenuItemPrice(Long id) {
        try {
            PriceResponse response = stub
                    .withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS)
                    .getMenuItemPrice(PriceRequest.newBuilder().setId(id).build());
            return Optional.of(new PriceView(response.getId(), new BigDecimal(response.getPrice())));
        } catch (StatusRuntimeException exception) {
            throw map(exception);
        }
    }

    private RuntimeException map(StatusRuntimeException exception) {
        return switch (exception.getStatus().getCode()) {
            case NOT_FOUND -> new LookupNotFoundException(exception.getStatus().getDescription());
            case UNAVAILABLE, DEADLINE_EXCEEDED ->
                    new LookupUnavailableException("Restaurant lookup temporarily unavailable");
            default -> new LookupRejectedException("Restaurant service rejected the lookup request");
        };
    }

    @PreDestroy
    public void shutdown() throws InterruptedException {
        channel.shutdown();
        channel.awaitTermination(5, TimeUnit.SECONDS);
    }
}
