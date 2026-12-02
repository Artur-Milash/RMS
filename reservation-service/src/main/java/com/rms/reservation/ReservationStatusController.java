package com.rms.reservation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/reservations")
public class ReservationStatusController {

    @GetMapping("/status")
    public Map<String, String> status() {
        return Map.of("service", "reservation-service", "status", "running");
    }
}
