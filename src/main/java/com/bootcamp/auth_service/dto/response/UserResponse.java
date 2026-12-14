package com.bootcamp.auth_service.dto.response;

import com.bootcamp.auth_service.model.enums.Role;

public record UserResponse(
        String id,
        String username,
        Role role
) {
}
