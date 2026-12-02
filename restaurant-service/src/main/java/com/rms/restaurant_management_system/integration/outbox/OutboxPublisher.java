package com.rms.restaurant_management_system.integration.outbox;

import com.rms.restaurant_management_system.integration.messaging.BusinessEventMessagingConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private static final long CONFIRM_TIMEOUT_SECONDS = 5;

    private final OutboxEventRepository repository;
    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(OutboxEventRepository repository, RabbitTemplate rabbitTemplate) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    public void publishPending() {
        for (OutboxEvent event : repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                publish(event);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                log.error("Interrupted while publishing outbox event {}", event.getEventId(), exception);
                return;
            } catch (ExecutionException | TimeoutException | AmqpException | IllegalStateException exception) {
                log.error("Could not publish outbox event {}; it will be retried", event.getEventId(), exception);
                return;
            }
        }
    }

    private void publish(OutboxEvent event)
            throws InterruptedException, ExecutionException, TimeoutException {
        CorrelationData correlationData = new CorrelationData(event.getEventId().toString());
        rabbitTemplate.convertAndSend(
                BusinessEventMessagingConfig.EXCHANGE,
                event.getRoutingKey(),
                event.getPayload(),
                this::persistentJsonMessage,
                correlationData
        );
        CorrelationData.Confirm confirm = correlationData.getFuture()
                .get(CONFIRM_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        if (!confirm.isAck()) {
            throw new IllegalStateException("Broker rejected event " + event.getEventId() + ": " + confirm.getReason());
        }

        event.setPublishedAt(LocalDateTime.now());
        repository.save(event);
    }

    private Message persistentJsonMessage(Message message) {
        MessageProperties properties = message.getMessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        return message;
    }
}
