package com.rms.restaurant_management_system.validation;

import com.rms.restaurant_management_system.auth.dto.RegisterRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidLoginTest {
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validLoginPassesComposedValidation() {
        RegisterRequest request = new RegisterRequest("Admin User", "admin", "secret1");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(request);

        assertTrue(violations.stream().noneMatch(violation ->
                violation.getPropertyPath().toString().equals("login")));
    }

    @Test
    void blankLoginFailsComposedValidation() {
        RegisterRequest request = new RegisterRequest("Admin User", " ", "secret1");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(request);

        assertFalse(violations.stream().noneMatch(violation ->
                violation.getPropertyPath().toString().equals("login")));
    }

    @Test
    void shortLoginFailsComposedValidation() {
        RegisterRequest request = new RegisterRequest("Admin User", "ad", "secret1");

        Set<ConstraintViolation<RegisterRequest>> violations = validator.validate(request);

        assertFalse(violations.stream().noneMatch(violation ->
                violation.getPropertyPath().toString().equals("login")));
    }
}
