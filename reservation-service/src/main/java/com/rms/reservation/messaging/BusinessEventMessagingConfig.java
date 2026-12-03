package com.rms.reservation.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BusinessEventMessagingConfig {
    public static final String EXCHANGE = "restaurant.business-events";

    @Bean
    public TopicExchange businessEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }
}
