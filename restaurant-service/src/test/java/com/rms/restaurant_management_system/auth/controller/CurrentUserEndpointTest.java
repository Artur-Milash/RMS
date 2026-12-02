package com.rms.restaurant_management_system.auth.controller;

import com.rms.restaurant_management_system.annotation.CurrentUserArgumentResolver;
import com.rms.restaurant_management_system.config.MvcArgumentResolverConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MeController.class)
@Import({MvcArgumentResolverConfig.class, CurrentUserArgumentResolver.class})
class CurrentUserEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "alice")
    void contextEndpoint_usesResolvedCurrentUserLogin() throws Exception {
        mockMvc.perform(get("/api/me/context"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("alice"));
    }
}
