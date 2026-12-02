package com.rms.restaurant_management_system.integration.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rms.restaurant_management_system.integration.event.BusinessEventData;
import com.rms.restaurant_management_system.integration.messaging.BusinessEventJsonConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxEventServiceTest {

    @Test
    void enqueueSerializesIndependentBusinessEventEnvelope() throws Exception {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        ObjectMapper objectMapper = new BusinessEventJsonConfig().businessEventObjectMapper();
        OutboxEventService service = new OutboxEventService(repository, objectMapper);

        service.enqueue(
                "ORDER_CREATED",
                "order.created",
                42L,
                new BusinessEventData.OrderCreated(42L, 3, "2026-12-01T10:00:00")
        );

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(captor.capture());
        JsonNode envelope = objectMapper.readTree(captor.getValue().getPayload());
        assertNotNull(envelope.get("eventId"));
        assertEquals("ORDER_CREATED", envelope.get("eventType").asText());
        assertEquals("42", envelope.get("aggregateId").asText());
        assertEquals("42", envelope.get("data").get("orderId").asText());
    }
}
