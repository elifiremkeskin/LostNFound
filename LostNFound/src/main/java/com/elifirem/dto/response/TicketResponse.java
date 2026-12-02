package com.elifirem.dto.response;

import com.elifirem.entity.Ticket;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TicketResponse(
        Long id,
        String title,
        String description,
        ETicketType type,
        ETicketStatus status,
        LocalDate eventDate,
        String location,
        Long categoryId,
        String categoryName,
        Long warehouseId,
        String warehouseName,
        String warehouseAddress,
        Long createdById,
        String createdByFullName,
        String externalContactInfo,
        Long matchedTicketId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean hasImage
) {
    public static TicketResponse fromEntity(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getType(),
                ticket.getStatus(),
                ticket.getEventDate(),
                ticket.getLocation(),
                ticket.getCategory().getId(),
                ticket.getCategory().getName(),
                ticket.getWarehouse() != null ? ticket.getWarehouse().getId() : null,
                ticket.getWarehouse() != null ? ticket.getWarehouse().getName() : null,
                ticket.getWarehouse() != null ? ticket.getWarehouse().getAddress() : null,
                ticket.getCreatedBy().getId(),
                ticket.getCreatedBy().getFullName(),
                ticket.getExternalContactInfo(),
                ticket.getMatchedTicket() != null ? ticket.getMatchedTicket().getId() : null,
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getImagePath() != null
        );
    }
}
