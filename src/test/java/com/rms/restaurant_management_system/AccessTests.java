package com.rms.restaurant_management_system;

import com.rms.restaurant_management_system.config.SecurityConfig;
import com.rms.restaurant_management_system.menu_item.controller.MenuItemController;
import com.rms.restaurant_management_system.menu_item.mapper.MenuItemMapper;
import com.rms.restaurant_management_system.menu_item.service.MenuService;
import com.rms.restaurant_management_system.product.controller.ProductController;
import com.rms.restaurant_management_system.product.mapper.ProductMapper;
import com.rms.restaurant_management_system.product.service.ProductService;
import com.rms.restaurant_management_system.user.controller.UserController;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import com.rms.restaurant_management_system.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ProductController.class,
        MenuItemController.class,
        UserController.class
})
@Import(SecurityConfig.class)
class AccessTests {

    private static final Instant TOKEN_ISSUED_AT = Instant.parse("2025-01-01T00:00:00Z");
    private static final Instant TOKEN_EXPIRES_AT = Instant.parse("2100-01-01T00:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private ProductController productController;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @MockitoBean
    private ProductMapper productMapper;

    @MockitoBean
    private MenuItemMapper menuItemMapper;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private MenuService menuService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    @WithAnonymousUser
    void anonymousUserCannotAccessProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    void authenticatedUserWithoutRequiredRoleCannotAccessProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CHEF")
    void chefCanAccessProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "WAITER")
    void waiterCannotAccessProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "WAITER")
    void waiterCanAccessMenuItems() throws Exception {
        mockMvc.perform(get("/api/menu-items"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CHEF")
    void chefCanAccessMenuItems() throws Exception {
        mockMvc.perform(get("/api/menu-items"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CHEF")
    void chefCannotDeleteProducts() throws Exception {
        mockMvc.perform(delete("/api/products/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void managerCanDeleteProducts() throws Exception {
        mockMvc.perform(delete("/api/products/1").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "WAITER")
    void waiterCannotAccessUsers() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void managerCanAccessUsers() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk());
    }

    private String token(String role) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("test")
                .issuedAt(TOKEN_ISSUED_AT)
                .expiresAt(TOKEN_EXPIRES_AT)
                .subject("tester")
                .claim("userId", 1L)
                .claim("roles", List.of("ROLE_" + role))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String keycloakToken(String role) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("test")
                .issuedAt(TOKEN_ISSUED_AT)
                .expiresAt(TOKEN_EXPIRES_AT)
                .subject("tester")
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Test
    void bearerTokenWithChefRoleCanReadProducts() throws Exception {
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + token("CHEF")))
                .andExpect(status().isOk());
    }

    @Test
    void keycloakBearerTokenWithWaiterRealmRoleCanReadMenuItems() throws Exception {
        mockMvc.perform(get("/api/menu-items").header("Authorization", "Bearer " + keycloakToken("WAITER")))
                .andExpect(status().isOk());
    }

    @Test
    void bearerTokenWithWaiterRoleCannotReadProducts() throws Exception {
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + token("WAITER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidBearerTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filterChainBlocksUsersPathForNonManagerBearer() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token("CHEF")))
                .andExpect(status().isForbidden());
    }

    @Test
    void filterChainAllowsUsersPathForManagerBearer() throws Exception {
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token("MANAGER")))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CHEF")
    void preAuthorizeBlocksMethodInvocationWithoutRequiredRole() {
        assertThrows(AccessDeniedException.class, () -> productController.delete(1L));
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void preAuthorizeAllowsMethodInvocationWithRequiredRole() {
        productController.delete(1L);
    }
}
