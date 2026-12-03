package com.rms.reporting.service;

import com.rms.reporting.repo.ConsumedBusinessEventRepository;
import com.rms.reporting.repo.PaidBillReportRepository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class BusinessEventConsumerService {

    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "ORDER_CREATED",
            "RESERVATION_CONFIRMED",
            "BILL_PAID"
    );

    private final ConsumedBusinessEventRepository repository;
    private final PaidBillReportRepository paidBillReportRepository;
    private final ObjectMapper objectMapper;

    public BusinessEventConsumerService(
            ConsumedBusinessEventRepository repository,
            PaidBillReportRepository paidBillReportRepository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.paidBillReportRepository = paidBillReportRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean consume(String message) {
        JsonNode event = parseEvent(message);
        String eventId = requiredText(event, "eventId");
        UUID.fromString(eventId);
        String eventType = requiredText(event, "eventType");
        if (!SUPPORTED_EVENT_TYPES.contains(eventType)) {
            throw new IllegalArgumentException("Unsupported business event type: " + eventType);
        }
        PaidBillData paidBillData = "BILL_PAID".equals(eventType) ? parsePaidBill(event) : null;
        String aggregateId = requiredText(event, "aggregateId");
        String occurredAt = requiredText(event, "occurredAt");

        int inserted = repository.insertIfAbsent(
                eventId,
                eventType,
                aggregateId,
                occurredAt,
                message,
                LocalDateTime.now()
        );
        if (inserted == 1 && paidBillData != null) {
            paidBillReportRepository.insertIfAbsent(
                    paidBillData.billId(),
                    paidBillData.amount(),
                    paidBillData.paymentTime()
            );
        }
        return inserted == 1;
    }

    private PaidBillData parsePaidBill(JsonNode event) {
        JsonNode data = event.get("data");
        if (data == null || !data.isObject()) {
            throw new IllegalArgumentException("BILL_PAID event is missing data");
        }

        long billId;
        BigDecimal amount;
        LocalDateTime paymentTime;
        try {
            billId = Long.parseLong(requiredText(data, "billId"));
            amount = new BigDecimal(requiredText(data, "amount"));
            paymentTime = LocalDateTime.parse(requiredText(data, "paymentTime"));
        } catch (NumberFormatException | DateTimeException exception) {
            throw new IllegalArgumentException("BILL_PAID event contains invalid bill data", exception);
        }
        if (billId <= 0 || amount.signum() < 0) {
            throw new IllegalArgumentException("BILL_PAID event contains invalid bill data");
        }
        return new PaidBillData(billId, amount, paymentTime);
    }

    private JsonNode parseEvent(String message) {
        try {
            JsonNode event = objectMapper.readTree(message);
            if (event == null || !event.isObject()) {
                throw new IllegalArgumentException("Business event must be a JSON object");
            }
            return event;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Business event is not valid JSON", exception);
        }
    }

    private String requiredText(JsonNode event, String field) {
        JsonNode value = event.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Business event is missing " + field);
        }
        return value.asText();
    }

    private record PaidBillData(long billId, BigDecimal amount, LocalDateTime paymentTime) {
    }
}
