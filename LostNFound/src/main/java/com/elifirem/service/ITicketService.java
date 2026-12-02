package com.elifirem.service;

import com.elifirem.dto.request.CreateTicketRequest;
import com.elifirem.dto.request.UpdateTicketStatusRequest;
import com.elifirem.dto.response.TicketImageData;
import com.elifirem.dto.response.TicketResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;

import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface ITicketService {
    TicketResponse createTicket(CreateTicketRequest request, User currentUser);
    TicketResponse getTicketById(Long id);
    List<TicketResponse> filterTickets(
            Long categoryId,
            Long warehouseId,
            ETicketType type,
            ETicketStatus status,
            LocalDate startDate,
            LocalDate endDate,
            String location,
            String keyword
    );
    List<TicketResponse> getMyTickets(User currentUser);
    TicketResponse matchTickets(Long lostTicketId, Long foundTicketId, User currentUser);
    TicketResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request, User currentUser);
    void deleteTicket(Long id, User currentUser);
    TicketResponse uploadTicketImage(Long id, MultipartFile file, User currentUser);
    TicketImageData getTicketImage(Long id);
}
