package com.gunasekhar.departmentapi.department.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DepartmentRequest(
        @Schema(example = "Engineering")
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @Schema(example = "Austin, TX")
        @NotBlank(message = "Address is required")
        @Size(max = 200, message = "Address must be at most 200 characters")
        String address,

        @Schema(example = "ENG")
        @NotBlank(message = "Code is required")
        @Pattern(regexp = "^[A-Za-z0-9_-]{2,20}$", message = "Code must be 2-20 letters, digits, underscores, or hyphens")
        String code) {
}
