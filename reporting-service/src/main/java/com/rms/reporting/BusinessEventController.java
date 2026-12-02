package com.rms.reporting;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/reports/events")
public class BusinessEventController {

    private final ConsumedBusinessEventRepository repository;

    public BusinessEventController(ConsumedBusinessEventRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<ConsumedBusinessEventView> getEvents() {
        return repository.findAllByOrderByReceivedAtDesc().stream()
                .map(ConsumedBusinessEventView::from)
                .toList();
    }
}
