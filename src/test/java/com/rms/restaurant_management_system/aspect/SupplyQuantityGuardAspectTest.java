package com.rms.restaurant_management_system.aspect;

import com.rms.restaurant_management_system.aop.SupplyQuantityGuardAspect;
import com.rms.restaurant_management_system.common.exception.InvalidQuantityException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SupplyQuantityGuardAspectTest {

    private final SupplyQuantityGuardAspect aspect = new SupplyQuantityGuardAspect();

    @Test
    void guardSupplyQuantity_positiveQuantity_proceeds() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Object expected = new Object();
        when(joinPoint.getArgs()).thenReturn(new Object[]{1L, 2L, new BigDecimal("1.5")});
        when(joinPoint.proceed()).thenReturn(expected);

        Object result = aspect.guardSupplyQuantity(joinPoint);

        assertSame(expected, result);
        verify(joinPoint).proceed();
    }

    @Test
    void guardSupplyQuantity_nonPositiveQuantity_doesNotProceed() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[]{1L, 2L, BigDecimal.ZERO});

        assertThrows(InvalidQuantityException.class,
                () -> aspect.guardSupplyQuantity(joinPoint));

        verify(joinPoint, never()).proceed();
    }
}
