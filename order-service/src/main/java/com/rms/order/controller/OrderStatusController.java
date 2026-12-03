package com.rms.order.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderStatusController {
    @GetMapping("/status")
    public Map<String, String> status() {
        return Map.of("service", "order-service", "status", "running");
    }
}
