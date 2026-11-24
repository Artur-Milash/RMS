package com.rms.restaurant_management_system.auth.service;

import com.rms.restaurant_management_system.common.exception.ForbiddenOperationException;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ForbiddenOperationException("Authentication required");
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            Number userId = jwt.getClaim("userId");
            if (userId != null) {
                return userId.longValue();
            }
        }
        String login = authentication.getName();
        return userRepository.findByLogin(login)
                .orElseGet(() -> provision(login, authentication))
                .getId();
    }

    private User provision(String login, Authentication authentication) {
        String fullName = login;
        if (authentication.getPrincipal() instanceof OidcUser oidcUser && oidcUser.getFullName() != null) {
            fullName = oidcUser.getFullName();
        }
        User user = User.builder()
                .login(login)
                .fullName(fullName)
                .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                .role(resolveRole(authentication))
                .active(true)
                .build();
        return userRepository.save(user);
    }

    private UserRole resolveRole(Authentication authentication) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority().replaceFirst("^ROLE_", "");
            if (Arrays.stream(UserRole.values()).anyMatch(role -> role.name().equals(name))) {
                return UserRole.valueOf(name);
            }
        }
        return UserRole.WAITER;
    }
}
