package com.elifirem.dto.response;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;

import java.time.LocalDateTime;

public record WarehouseResponse(
        Long id,
        String name,
        String location,
        String address,
        LocalDateTime createdAt,
        Long adminId,
        String adminFullName
) {
    public static WarehouseResponse fromEntity(Warehouse warehouse) {
        return fromEntity(warehouse, null);
    }

    public static WarehouseResponse fromEntity(Warehouse warehouse, User admin) {
        return new WarehouseResponse(
                warehouse.getId(),
                warehouse.getName(),
                warehouse.getLocation(),
                warehouse.getAddress(),
                warehouse.getCreatedAt(),
                admin != null ? admin.getId() : null,
                admin != null ? admin.getFullName() : null
        );
    }
}
