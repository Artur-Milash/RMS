package com.rms.restaurant_management_system.auth.dto;

import com.rms.restaurant_management_system.validation.ValidLogin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank String fullName,
        @ValidLogin String login,
        @NotBlank @Size(min = 6) String password
) {
}
