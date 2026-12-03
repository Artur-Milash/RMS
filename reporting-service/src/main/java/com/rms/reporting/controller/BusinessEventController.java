package com.rms.reporting.controller;

import com.rms.reporting.dto.ConsumedBusinessEventView;
import com.rms.reporting.service.BusinessEventConsumerService;
import com.rms.reporting.service.BusinessEventQueryService;

import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/reports/events")
public class BusinessEventController {

    private final BusinessEventQueryService queryService;
    private final BusinessEventConsumerService consumerService;
    private final String serviceToken;

    public BusinessEventController(
            BusinessEventQueryService queryService,
            BusinessEventConsumerService consumerService,
            @Value("${app.internal.service-token}") String serviceToken
    ) {
        this.queryService = queryService;
        this.consumerService = consumerService;
        this.serviceToken = serviceToken;
    }

    @GetMapping
    public List<ConsumedBusinessEventView> getEvents() {
        return queryService.getEvents();
    }

    @PostMapping
    public ResponseEntity<Void> receive(
            @RequestBody String event,
            @RequestHeader(value = "X-Service-Token", required = false) String token
    ) {
        if (token == null || !MessageDigest.isEqual(
                serviceToken.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        consumerService.consume(event);
        return ResponseEntity.accepted().build();
    }
}
