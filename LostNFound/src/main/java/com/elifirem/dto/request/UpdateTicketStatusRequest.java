package com.elifirem.dto.request;

import com.elifirem.entity.enums.ETicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTicketStatusRequest(
        @NotNull(message = "Yeni durum bilgisi boş bırakılamaz")
        ETicketStatus status
) {}
