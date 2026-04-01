package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.Role;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Size(min = 2, max = 100)
        String fullName,
        Role role,
        Boolean active
) {
}
