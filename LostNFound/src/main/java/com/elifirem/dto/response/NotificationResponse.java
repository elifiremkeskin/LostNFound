package com.elifirem.dto.response;

import com.elifirem.entity.Notification;
import com.elifirem.entity.enums.ENotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        ENotificationType type,
        String title,
        String message,
        Long ticketId,
        Long relatedTicketId,
        String warehouseName,
        String warehouseLocation,
        boolean read,
        LocalDateTime createdAt
) {
    public static NotificationResponse fromEntity(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.getTicketId(),
                n.getRelatedTicketId(),
                n.getWarehouseName(),
                n.getWarehouseLocation(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}
