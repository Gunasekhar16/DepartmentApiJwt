package com.gunasekhar.departmentapi.auth.dto;

import com.gunasekhar.departmentapi.user.Role;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthResponse(
        @Schema(example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,
        @Schema(example = "Bearer")
        String tokenType,
        @Schema(example = "86400000")
        long expiresInMs,
        @Schema(example = "ada")
        String username,
        @Schema(example = "USER")
        Role role) {
}
