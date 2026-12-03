package com.rms.reporting.messaging;

import com.rms.reporting.messaging.BusinessEventMessagingConfig;
import com.rms.reporting.service.BusinessEventConsumerService;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class BusinessEventListener {

    private final BusinessEventConsumerService consumerService;

    public BusinessEventListener(BusinessEventConsumerService consumerService) {
        this.consumerService = consumerService;
    }

    @RabbitListener(queues = BusinessEventMessagingConfig.REPORTING_QUEUE)
    public void receive(Message message) {
        consumerService.consume(new String(message.getBody(), StandardCharsets.UTF_8));
    }
}
