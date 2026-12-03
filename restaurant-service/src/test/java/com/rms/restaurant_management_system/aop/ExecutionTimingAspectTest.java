package com.rms.restaurant_management_system.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExecutionTimingAspectTest {

    private final ExecutionTimingAspect aspect = new ExecutionTimingAspect();

    @Test
    void proceedsAndReturnsTheTargetResult() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.proceed()).thenReturn("result");
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("SupplyService.addSupply()");

        assertEquals("result", aspect.measureExecutionTime(joinPoint));
        verify(joinPoint).proceed();
    }

    @Test
    void propagatesTargetFailure() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        IllegalStateException failure = new IllegalStateException("failed");
        doThrow(failure).when(joinPoint).proceed();
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("SupplyService.addSupply()");

        assertSame(failure, assertThrows(
                IllegalStateException.class,
                () -> aspect.measureExecutionTime(joinPoint)
        ));
        verify(joinPoint).proceed();
    }
}
