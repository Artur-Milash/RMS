package com.rms.restaurant_management_system.aspect;

import com.rms.restaurant_management_system.aop.ExecutionTimingAspect;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExecutionTimingAspectTest {

    private final ExecutionTimingAspect aspect = new ExecutionTimingAspect();

    @Test
    void measureExecutionTime_proceedsAndReturnsResult() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        Object expected = new Object();
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("SupplyService.addSupply()");
        when(joinPoint.proceed()).thenReturn(expected);

        Object result = aspect.measureExecutionTime(joinPoint);

        assertSame(expected, result);
        verify(joinPoint).proceed();
    }
}
