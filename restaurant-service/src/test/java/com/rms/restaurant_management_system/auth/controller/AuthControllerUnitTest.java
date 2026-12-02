package com.rms.restaurant_management_system.auth.controller;

import com.rms.restaurant_management_system.auth.dto.LoginRequest;
import com.rms.restaurant_management_system.auth.dto.RegisterRequest;
import com.rms.restaurant_management_system.auth.dto.TokenResponse;
import com.rms.restaurant_management_system.auth.service.JwtTokenService;
import com.rms.restaurant_management_system.common.exception.DuplicateLoginException;
import com.rms.restaurant_management_system.user.dto.UserResponse;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerUnitTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthController authController;

    @Test
    void register_validRequest_createsUserAuthenticatesAndReturnsCreatedToken() {
        RegisterRequest request = new RegisterRequest("Alice Smith", "alice", "secret1");
        Authentication authentication = authentication("alice");
        TokenResponse token = token();
        when(userService.register(request)).thenReturn(userResponse());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(jwtTokenService.issueToken(authentication)).thenReturn(token);

        var response = authController.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertSame(token, response.getBody());
        verify(userService).register(request);
        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertEquals("alice", captor.getValue().getName());
        assertEquals("secret1", captor.getValue().getCredentials());
        verify(jwtTokenService).issueToken(authentication);
    }

    @Test
    void register_duplicateLogin_propagatesFailureWithoutAuthenticating() {
        RegisterRequest request = new RegisterRequest("Alice Smith", "alice", "secret1");
        when(userService.register(request)).thenThrow(new DuplicateLoginException("Login already exists"));

        DuplicateLoginException exception =
                assertThrows(DuplicateLoginException.class, () -> authController.register(request));

        assertEquals("Login already exists", exception.getMessage());
        verify(userService).register(request);
        verifyNoInteractions(authenticationManager, jwtTokenService);
    }

    @Test
    void login_validCredentialsReturnsToken() {
        LoginRequest request = new LoginRequest("alice", "secret1");
        Authentication authentication = authentication("alice");
        TokenResponse token = token();
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(jwtTokenService.issueToken(authentication)).thenReturn(token);

        var response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(token, response.getBody());
        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertEquals("alice", captor.getValue().getName());
        assertEquals("secret1", captor.getValue().getCredentials());
        verify(jwtTokenService).issueToken(authentication);
        verifyNoInteractions(userService);
    }

    @Test
    void login_invalidCredentialsPropagatesFailureWithoutIssuingToken() {
        LoginRequest request = new LoginRequest("alice", "wrong");
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authController.login(request));

        verify(authenticationManager).authenticate(any(Authentication.class));
        verify(jwtTokenService, never()).issueToken(any(Authentication.class));
        verifyNoInteractions(userService);
    }

    private static Authentication authentication(String login) {
        return UsernamePasswordAuthenticationToken.authenticated(
                login, null, List.of(new SimpleGrantedAuthority("ROLE_WAITER")));
    }

    private static UserResponse userResponse() {
        return new UserResponse(1L, "Alice Smith", "alice", UserRole.WAITER, true);
    }

    private static TokenResponse token() {
        return new TokenResponse("access-token", "Bearer", 3600, 1L, "alice", "Alice Smith", UserRole.WAITER);
    }
}
