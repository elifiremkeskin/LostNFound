package com.elifirem.dto.response;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        ERole role,
        Long warehouseId,
        String warehouseName,
        LocalDateTime createdAt
) {
    public static UserResponse fromEntity(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getWarehouse() != null ? user.getWarehouse().getId() : null,
                user.getWarehouse() != null ? user.getWarehouse().getName() : null,
                user.getCreatedAt()
        );
    }
}
