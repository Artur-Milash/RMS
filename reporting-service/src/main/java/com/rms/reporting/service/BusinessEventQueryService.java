package com.rms.reporting.service;

import com.rms.reporting.dto.ConsumedBusinessEventView;
import com.rms.reporting.repo.ConsumedBusinessEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BusinessEventQueryService {
    private final ConsumedBusinessEventRepository repository;

    public BusinessEventQueryService(ConsumedBusinessEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ConsumedBusinessEventView> getEvents() {
        return repository.findAllByOrderByReceivedAtDesc().stream()
                .map(ConsumedBusinessEventView::from)
                .toList();
    }
}
