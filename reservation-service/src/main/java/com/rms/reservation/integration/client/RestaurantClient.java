package com.rms.reservation.integration.client;

import com.rms.reservation.model.Reservation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class RestaurantClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public RestaurantClient(
            RestTemplate restTemplate,
            @Value("${app.restaurant.base-url:http://localhost:8080}") String baseUrl
    ) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public TableView getTable(Long id) {
        return restTemplate.getForObject(baseUrl + "/internal/tables/{id}", TableView.class, id);
    }

    public record TableView(Long id, Integer number, Integer seatsCount, String status) {
    }
}
