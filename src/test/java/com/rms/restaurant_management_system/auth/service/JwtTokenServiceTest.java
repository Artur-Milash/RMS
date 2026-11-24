package com.rms.restaurant_management_system.auth.service;

import com.rms.restaurant_management_system.auth.dto.TokenResponse;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtTokenServiceTest {

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private JwtTokenService jwtTokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtTokenService, "expirationSeconds", 3600L);
    }

    @Test
    void issueToken_existingUser_returnsTokenResponseWithUserData() {
        User user = User.builder().id(4L).login("alice").fullName("Alice Smith").role(UserRole.CHEF).active(true).build();
        Authentication authentication = new TestingAuthenticationToken("alice", "password");
        Jwt jwt = Jwt.withTokenValue("signed-token").header("alg", "HS256").subject("alice").build();
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(user));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);

        TokenResponse result = jwtTokenService.issueToken(authentication);

        assertEquals("signed-token", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(3600L, result.expiresIn());
        assertEquals(4L, result.userId());
        assertEquals("alice", result.login());
        assertEquals("Alice Smith", result.fullName());
        assertEquals(UserRole.CHEF, result.role());
    }

    @Test
    void issueToken_existingUser_encodesClaimsWithUserIdentityAndExpiration() {
        User user = User.builder().id(4L).login("alice").fullName("Alice Smith").role(UserRole.MANAGER).active(true).build();
        Authentication authentication = new TestingAuthenticationToken("alice", "password");
        Jwt jwt = Jwt.withTokenValue("signed-token").header("alg", "HS256").subject("alice").build();
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(user));
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);

        jwtTokenService.issueToken(authentication);

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());
        JwtClaimsSet claims = captor.getValue().getClaims();
        assertEquals("restaurant-management-system", claims.getClaimAsString("iss"));
        assertEquals("alice", claims.getSubject());
        assertEquals(4L, claims.<Long>getClaim("userId"));
        assertEquals("Alice Smith", claims.getClaimAsString("fullName"));
        assertEquals(List.of("ROLE_MANAGER"), claims.<List<String>>getClaim("roles"));
        assertEquals(Duration.ofSeconds(3600), Duration.between(claims.getIssuedAt(), claims.getExpiresAt()));
        assertEquals(MacAlgorithm.HS256, captor.getValue().getJwsHeader().getAlgorithm());
    }

    @Test
    void issueToken_unknownUser_throwsResourceNotFoundExceptionAndDoesNotEncode() {
        Authentication authentication = new TestingAuthenticationToken("ghost", "password");
        when(userRepository.findByLogin("ghost")).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> jwtTokenService.issueToken(authentication));

        assertEquals("User not found", exception.getMessage());
        verifyNoInteractions(jwtEncoder);
    }
}
