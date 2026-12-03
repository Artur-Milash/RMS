package com.rms.restaurant_management_system.aop;

import com.rms.restaurant_management_system.common.exception.InvalidQuantityException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SupplyQuantityGuardAspectTest {

    private final SupplyQuantityGuardAspect aspect = new SupplyQuantityGuardAspect();

    @Test
    void positiveQuantityProceeds() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[]{BigDecimal.ONE});
        when(joinPoint.proceed()).thenReturn("saved");

        assertEquals("saved", aspect.guardSupplyQuantity(joinPoint));
        verify(joinPoint).proceed();
    }

    @Test
    void nonPositiveQuantityFailsWithoutProceeding() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[]{BigDecimal.ZERO});

        assertThrows(InvalidQuantityException.class, () -> aspect.guardSupplyQuantity(joinPoint));
        verify(joinPoint, never()).proceed();
    }
}
