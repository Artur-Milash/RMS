package com.rms.restaurant_management_system.auth.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MeControllerTest {

    private final MeController meController = new MeController();

    @Test
    void me_oidcPrincipal_filtersAndSortsRoles() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "alice",
                null,
                List.of(
                        new SimpleGrantedAuthority("ROLE_WAITER"),
                        new SimpleGrantedAuthority("SCOPE_profile"),
                        new SimpleGrantedAuthority("ROLE_MANAGER")));

        MeController.MeResponse response = meController.me(authentication);

        assertEquals("alice", response.login());
        assertEquals(List.of("MANAGER", "WAITER"), response.roles());
        assertEquals("OIDC", response.authType());
    }

    @Test
    void me_jwtPrincipal_reportsJwtAuthenticationType() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("bob").build();
        var authentication = new JwtAuthenticationToken(jwt, List.of());

        MeController.MeResponse response = meController.me(authentication);

        assertEquals("bob", response.login());
        assertEquals(List.of(), response.roles());
        assertEquals("JWT", response.authType());
    }
}
