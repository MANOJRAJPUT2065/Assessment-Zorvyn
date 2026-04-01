package com.zorvyn.finance.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        UserResponse user
) {
}
