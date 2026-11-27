package com.elifirem.dto.response;
import com.elifirem.entity.Warehouse;

import java.time.LocalDateTime;

public record WarehouseResponse(
        Long id,
        String name,
        String location,
        LocalDateTime createdAt
) {
    public static WarehouseResponse fromEntity(Warehouse warehouse) {
        return new WarehouseResponse(
                warehouse.getId(),
                warehouse.getName(),
                warehouse.getLocation(),
                warehouse.getCreatedAt()
        );
    }
}
