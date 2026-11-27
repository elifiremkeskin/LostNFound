package com.elifirem.dto.response;

import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;

public record AuthResponse(
        String token,
        Long userId,
        String username,
        String fullName,
        ERole role,
        Long warehouseId
) {
    public static AuthResponse fromEntity(User user, String token) {
        return new AuthResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getWarehouse() != null ? user.getWarehouse().getId() : null
        );
    }
}
