package com.rms.restaurant_management_system.aop;

import com.rms.restaurant_management_system.common.exception.InvalidQuantityException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Aspect
@Component
public class SupplyQuantityGuardAspect {

    @Around("@annotation(com.rms.restaurant_management_system.annotation.SupplyQuantityGuard)")
    public Object guardSupplyQuantity(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] arguments = joinPoint.getArgs();
        for (Object argument : arguments) {
            if (argument instanceof BigDecimal quantity) {
                if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new InvalidQuantityException("Quantity must be positive");
                }
            }
        }
        return joinPoint.proceed();
    }
}
