package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$")
        String username,
        @NotBlank
        @Size(min = 2, max = 100)
        String fullName,
        @NotNull
        Role role,
        @NotNull
        Boolean active
) {
}
