package com.rms.restaurant_management_system.aspect;

import com.rms.restaurant_management_system.aop.ReservationMutationAuditAspect;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationMutationAuditAspectTest {

    private final ReservationMutationAuditAspect aspect = new ReservationMutationAuditAspect();

    @Test
    void auditReservationMutation_logsReservationId() {
        JoinPoint joinPoint = mock(JoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.getArgs()).thenReturn(new Object[]{42L});
        when(signature.getName()).thenReturn("cancelReservation");

        aspect.auditReservationMutation(joinPoint);

        verify(joinPoint).getArgs();
    }
}
