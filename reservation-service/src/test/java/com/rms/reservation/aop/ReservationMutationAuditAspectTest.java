package com.rms.reservation.aop;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.rms.reservation.annotation.ReservationMutationAudit;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationMutationAuditAspectTest {

    @Test
    void annotatedMethodTriggersAuditAdviceAfterReturning() {
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(new ReservationOperations());
        proxyFactory.addAspect(new ReservationMutationAuditAspect());
        ReservationOperations operations = proxyFactory.getProxy();

        Logger logger = (Logger) LoggerFactory.getLogger(ReservationMutationAuditAspect.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            assertEquals(42L, operations.confirm(42L));
            assertEquals(1, appender.list.size());
            assertTrue(appender.list.get(0).getFormattedMessage().contains("reservationId=42"));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    public static class ReservationOperations {

        @ReservationMutationAudit
        public Long confirm(Long reservationId) {
            return reservationId;
        }
    }
}
