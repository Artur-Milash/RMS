package com.rms.restaurant_management_system.integration.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class BusinessEventMessagingConfig {

    public static final String EXCHANGE = "restaurant.business-events";
    public static final String REPORTING_QUEUE = "reporting.business-events";

    @Bean
    public TopicExchange businessEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue reportingBusinessEventsQueue() {
        return QueueBuilder.durable(REPORTING_QUEUE).build();
    }

    @Bean
    public Binding reportingBusinessEventsBinding(
            Queue reportingBusinessEventsQueue,
            TopicExchange businessEventsExchange
    ) {
        return BindingBuilder.bind(reportingBusinessEventsQueue)
                .to(businessEventsExchange)
                .with("#");
    }
}
