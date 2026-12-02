package com.rms.restaurant_management_system.auth.controller;

import com.rms.restaurant_management_system.auth.dto.RegisterRequest;
import com.rms.restaurant_management_system.auth.dto.TokenResponse;
import com.rms.restaurant_management_system.auth.service.JwtTokenService;
import com.rms.restaurant_management_system.common.exception.GlobalExceptionHandler;
import com.rms.restaurant_management_system.user.dto.UserResponse;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private UserService userService;

    @Test
    void invalidCredentialsReturnUnauthorized() throws Exception {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"admin","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid login or password"));
    }

    @Test
    void validCredentialsReturnToken() throws Exception {
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                "admin", null, List.of());
        TokenResponse token = new TokenResponse("access-token", "Bearer", 3600,
                1L, "admin", "Default Admin", UserRole.MANAGER);
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(jwtTokenService.issueToken(authentication)).thenReturn(token);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"admin","password":"admin"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.login").value("admin"));
    }

    @Test
    void validRegistrationReturnsCreatedToken() throws Exception {
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                "new-user", null, List.of());
        TokenResponse token = new TokenResponse("new-access-token", "Bearer", 3600,
                2L, "new-user", "New User", UserRole.WAITER);
        when(userService.register(any(RegisterRequest.class)))
                .thenReturn(new UserResponse(2L, "New User", "new-user", UserRole.WAITER, true));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(jwtTokenService.issueToken(authentication)).thenReturn(token);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"New User","login":"new-user","password":"secret1"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.role").value("WAITER"));

        verify(userService).register(new RegisterRequest("New User", "new-user", "secret1"));
        verify(jwtTokenService).issueToken(authentication);
    }

    @Test
    void invalidRegistration_isRejectedBeforeCallingServices() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"","login":"ab","password":"123"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService, authenticationManager, jwtTokenService);
    }
}
