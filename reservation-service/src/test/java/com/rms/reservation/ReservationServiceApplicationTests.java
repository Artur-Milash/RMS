package com.rms.reservation;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.aop.Advisor;
import org.springframework.aop.aspectj.AspectJAfterReturningAdvice;
import org.springframework.aop.framework.Advised;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;

@SpringBootTest(properties = "spring.liquibase.enabled=false")
class ReservationServiceApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void contextLoads() {
    }

    @Test
    void reservationControllerHasAuditAdviceInSpringContext() {
        Object controller = applicationContext.getBean(
                "reservationController"
        );
        Assertions.assertTrue(controller instanceof Advised);

        Advised advisedController = (Advised) controller;
        Assertions.assertTrue(Arrays.stream(advisedController.getAdvisors())
                .map(Advisor::getAdvice)
                .anyMatch(AspectJAfterReturningAdvice.class::isInstance));
    }
}
