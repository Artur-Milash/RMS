package com.rms.restaurant_management_system.auth.controller;

import com.rms.restaurant_management_system.annotation.CurrentUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/me")
public class MeController {

    public record MeResponse(String login, List<String> roles, String authType) {
    }

    @GetMapping
    public MeResponse me(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring(5))
                .sorted()
                .toList();
        String authType = authentication.getPrincipal() instanceof org.springframework.security.oauth2.jwt.Jwt
                ? "JWT"
                : "OIDC";
        return new MeResponse(authentication.getName(), roles, authType);
    }

    @GetMapping("/context")
    public MeResponse context(@CurrentUser String login, Authentication authentication) {
        MeResponse response = me(authentication);
        return new MeResponse(login, response.roles(), response.authType());
    }
}
