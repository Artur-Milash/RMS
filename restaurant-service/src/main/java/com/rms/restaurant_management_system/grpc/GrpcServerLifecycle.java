package com.rms.restaurant_management_system.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@ConditionalOnProperty(name = "app.grpc.enabled", havingValue = "true")
public class GrpcServerLifecycle {
    private final Server server;

    public GrpcServerLifecycle(
            RestaurantLookupGrpcService service,
            @Value("${app.grpc.port:9090}") int port
    ) throws IOException {
        this.server = ServerBuilder.forPort(port).addService(service).build();
    }

    @PostConstruct
    public void start() throws IOException {
        server.start();
    }

    @PreDestroy
    public void stop() {
        server.shutdown();
    }
}
