package com.rms.restaurant_management_system.auth.service;

import com.rms.restaurant_management_system.common.exception.ForbiddenOperationException;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CurrentUserService currentUserService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate(Authentication authentication) {
        SecurityContextHolder.setContext(new SecurityContextImpl(authentication));
    }

    private static UsernamePasswordAuthenticationToken tokenWithAuthorities(String login, String... authorities) {
        List<SimpleGrantedAuthority> granted = java.util.Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new UsernamePasswordAuthenticationToken(login, "password", granted);
    }

    private void stubSaveAssigningId(long id) {
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(id);
            return saved;
        });
    }

    @Test
    void currentUserId_noAuthentication_throwsForbiddenOperationException() {
        SecurityContextHolder.clearContext();

        ForbiddenOperationException exception =
                assertThrows(ForbiddenOperationException.class, () -> currentUserService.currentUserId());

        assertEquals("Authentication required", exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void currentUserId_notAuthenticatedToken_throwsForbiddenOperationException() {
        authenticate(new UsernamePasswordAuthenticationToken("alice", "password"));

        assertThrows(ForbiddenOperationException.class, () -> currentUserService.currentUserId());

        verifyNoInteractions(userRepository);
    }

    @Test
    void currentUserId_jwtWithUserIdClaim_returnsClaimWithoutRepositoryLookup() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("alice").claim("userId", 42).build();
        authenticate(new JwtAuthenticationToken(jwt, List.of()));

        Long result = currentUserService.currentUserId();

        assertEquals(42L, result);
        verifyNoInteractions(userRepository);
    }

    @Test
    void currentUserId_jwtWithoutUserIdClaim_looksUpUserBySubject() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("alice").build();
        authenticate(new JwtAuthenticationToken(jwt, List.of()));
        when(userRepository.findByLogin("alice"))
                .thenReturn(Optional.of(User.builder().id(7L).login("alice").build()));

        Long result = currentUserService.currentUserId();

        assertEquals(7L, result);
    }

    @Test
    void currentUserId_knownLogin_returnsExistingUserIdWithoutProvisioning() {
        authenticate(tokenWithAuthorities("alice", "ROLE_WAITER"));
        when(userRepository.findByLogin("alice"))
                .thenReturn(Optional.of(User.builder().id(3L).login("alice").build()));

        Long result = currentUserService.currentUserId();

        assertEquals(3L, result);
        verify(userRepository, never()).save(any());
    }

    @Test
    void currentUserId_unknownLogin_provisionsUserWithRoleFromAuthorities() {
        authenticate(tokenWithAuthorities("newbie", "SCOPE_read", "ROLE_CHEF"));
        when(userRepository.findByLogin("newbie")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        stubSaveAssigningId(11L);

        Long result = currentUserService.currentUserId();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(11L, result);
        assertEquals("newbie", captor.getValue().getLogin());
        assertEquals("newbie", captor.getValue().getFullName());
        assertEquals("encoded", captor.getValue().getPasswordHash());
        assertEquals(UserRole.CHEF, captor.getValue().getRole());
        assertTrue(captor.getValue().isActive());
    }

    @Test
    void currentUserId_unknownLoginWithoutRecognizedRole_provisionsWaiter() {
        authenticate(tokenWithAuthorities("newbie", "SCOPE_read", "ROLE_UNKNOWN"));
        when(userRepository.findByLogin("newbie")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        stubSaveAssigningId(12L);

        currentUserService.currentUserId();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(UserRole.WAITER, captor.getValue().getRole());
    }

    @Test
    void currentUserId_unknownLoginWithoutAuthorities_provisionsWaiter() {
        authenticate(tokenWithAuthorities("newbie"));
        when(userRepository.findByLogin("newbie")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        stubSaveAssigningId(13L);

        currentUserService.currentUserId();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(UserRole.WAITER, captor.getValue().getRole());
    }

    @Test
    void currentUserId_oidcPrincipalWithFullName_provisionsUserWithOidcFullName() {
        OidcUser oidcUser = Mockito.mock(OidcUser.class);
        when(oidcUser.getName()).thenReturn("oidc-login");
        when(oidcUser.getFullName()).thenReturn("Olga Oidc");
        authenticate(new UsernamePasswordAuthenticationToken(oidcUser, null,
                List.of(new SimpleGrantedAuthority("ROLE_MANAGER"))));
        when(userRepository.findByLogin("oidc-login")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        stubSaveAssigningId(14L);

        Long result = currentUserService.currentUserId();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(14L, result);
        assertEquals("oidc-login", captor.getValue().getLogin());
        assertEquals("Olga Oidc", captor.getValue().getFullName());
        assertEquals(UserRole.MANAGER, captor.getValue().getRole());
    }

    @Test
    void currentUserId_oidcPrincipalWithoutFullName_usesLoginAsFullName() {
        OidcUser oidcUser = Mockito.mock(OidcUser.class);
        when(oidcUser.getName()).thenReturn("oidc-login");
        authenticate(new UsernamePasswordAuthenticationToken(oidcUser, null, List.of()));
        when(userRepository.findByLogin("oidc-login")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        stubSaveAssigningId(15L);

        currentUserService.currentUserId();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("oidc-login", captor.getValue().getFullName());
    }
}
