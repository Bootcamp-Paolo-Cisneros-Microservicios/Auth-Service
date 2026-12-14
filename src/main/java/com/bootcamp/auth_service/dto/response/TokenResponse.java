package com.bootcamp.auth_service.dto.response;

public record TokenResponse(
        String token,
        long expiresIn
) {
}
