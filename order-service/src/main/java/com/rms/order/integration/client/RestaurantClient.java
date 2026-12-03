package com.rms.order.integration.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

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

    public UserView getUser(Long id) {
        return restTemplate.getForObject(baseUrl + "/internal/users/{id}", UserView.class, id);
    }

    public UserView getCurrentUser(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        ResponseEntity<UserView> response = restTemplate.exchange(
                baseUrl + "/internal/users/current",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                UserView.class
        );
        return response.getBody();
    }

    public PriceView getMenuItemPrice(Long id) {
        return restTemplate.getForObject(baseUrl + "/internal/menu-items/{id}/price", PriceView.class, id);
    }

    public record TableView(Long id, Integer number, Integer seatsCount, String status) {
    }

    public record UserView(Long id, String role, boolean active) {
    }

    public record PriceView(Long id, BigDecimal price) {
    }
}
