package com.rms.restaurant_management_system.aop;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ReservationMutationAuditAspect {

    private static final Logger log = LoggerFactory.getLogger(ReservationMutationAuditAspect.class);

    @AfterReturning("@annotation(com.rms.restaurant_management_system.annotation.ReservationMutationAudit)")
    public void auditReservationMutation(JoinPoint joinPoint) {
        Object[] arguments = joinPoint.getArgs();
        Object reservationId = arguments.length > 0 ? arguments[0] : null;
        log.info("Reservation mutation succeeded: method={}, reservationId={}",
                joinPoint.getSignature().getName(), reservationId);
    }
}
