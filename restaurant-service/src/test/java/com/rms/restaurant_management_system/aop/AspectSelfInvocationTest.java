package com.rms.restaurant_management_system.aop;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.rms.restaurant_management_system.annotation.TimedOperation;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AspectSelfInvocationTest {

    @Test
    void externalCallRunsAdviceButSelfInvocationDoesNot() {
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(new SelfCallingService());
        proxyFactory.addAspect(new ExecutionTimingAspect());
        SelfCallingService service = proxyFactory.getProxy();

        Logger logger = (Logger) LoggerFactory.getLogger(ExecutionTimingAspect.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            assertEquals("completed", service.annotatedOperation());
            assertEquals(1, appender.list.size());

            appender.list.clear();
            assertEquals("completed", service.callInternally());
            assertTrue(appender.list.isEmpty());
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    public static class SelfCallingService {

        @TimedOperation
        public String annotatedOperation() {
            return "completed";
        }

        public String callInternally() {
            return annotatedOperation();
        }
    }
}
