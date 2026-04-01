package com.zorvyn.finance.security;

import com.zorvyn.finance.domain.Role;

public record RequestUser(
        Long id,
        String username,
        String fullName,
        Role role,
        boolean active
) {
}
