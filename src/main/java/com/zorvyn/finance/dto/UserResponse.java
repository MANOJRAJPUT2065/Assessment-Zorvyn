package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.Role;
import java.time.Instant;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        Role role,
        boolean active,
        Instant createdAt
) {
}
