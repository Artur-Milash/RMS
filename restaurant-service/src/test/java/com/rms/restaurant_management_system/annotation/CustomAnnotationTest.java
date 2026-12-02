package com.rms.restaurant_management_system.annotation;

import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomAnnotationTest {

    @Test
    void customAnnotations_useRuntimeRetentionAndMethodTarget() {
        assertRuntimeMethodAnnotation(TimedOperation.class);
        assertRuntimeMethodAnnotation(SupplyQuantityGuard.class);
        assertRuntimeMethodAnnotation(ReservationMutationAudit.class);
    }

    @Test
    void currentUserAnnotation_usesRuntimeRetentionAndParameterTarget() {
        Retention retention = CurrentUser.class.getAnnotation(Retention.class);
        Target target = CurrentUser.class.getAnnotation(Target.class);
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
        assertArrayEquals(new ElementType[]{ElementType.PARAMETER}, target.value());
    }

    private void assertRuntimeMethodAnnotation(Class<?> annotationType) {
        Retention retention = annotationType.getAnnotation(Retention.class);
        Target target = annotationType.getAnnotation(Target.class);
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
        assertArrayEquals(new ElementType[]{ElementType.METHOD}, target.value());
    }
}
