package com.rms.restaurant_management_system.annotation;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.web.context.request.ServletWebRequest;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurrentUserArgumentResolverTest {

    private final CurrentUserArgumentResolver resolver = new CurrentUserArgumentResolver();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void supportsParameter_returnsTrueOnlyForAnnotatedParameter() throws Exception {
        Method method = TestController.class.getDeclaredMethod("annotated", String.class);
        MethodParameter annotated = new MethodParameter(method, 0);
        Method plainMethod = TestController.class.getDeclaredMethod("plain", String.class);
        MethodParameter plain = new MethodParameter(plainMethod, 0);

        assertTrue(resolver.supportsParameter(annotated));
        assertFalse(resolver.supportsParameter(plain));
    }

    @Test
    void resolveArgument_returnsAuthenticatedUserNameAsString() throws Exception {
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated("alice", null, java.util.List.of());
        SecurityContextHolder.setContext(new SecurityContextImpl(authentication));
        Method method = TestController.class.getDeclaredMethod("annotated", String.class);
        MethodParameter parameter = new MethodParameter(method, 0);

        Object value = resolver.resolveArgument(
                parameter,
                null,
                new ServletWebRequest(new MockHttpServletRequest()),
                null);

        assertEquals("alice", value);
        assertEquals(String.class, parameter.getParameterType());
    }

    private static class TestController {

        void annotated(@CurrentUser String login) {
        }

        void plain(String login) {
        }
    }
}
