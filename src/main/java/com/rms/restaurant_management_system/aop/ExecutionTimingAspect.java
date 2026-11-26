package com.rms.restaurant_management_system.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ExecutionTimingAspect {

    private static final Logger log = LoggerFactory.getLogger(ExecutionTimingAspect.class);

    @Around("@annotation(com.rms.restaurant_management_system.annotation.TimedOperation)")
    public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long startedAt = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000;
            log.info("Timed operation {} completed in {} ms",
                    joinPoint.getSignature().toShortString(), elapsedMillis);
        }
    }
}
