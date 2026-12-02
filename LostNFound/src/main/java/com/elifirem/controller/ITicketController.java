package com.elifirem.controller;

import com.elifirem.dto.request.CreateTicketRequest;
import com.elifirem.dto.request.UpdateTicketRequest;
import com.elifirem.dto.request.UpdateTicketStatusRequest;
import com.elifirem.dto.response.TicketResponse;
import org.springframework.core.io.Resource;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface ITicketController {
    ResponseEntity<TicketResponse> createTicket(CreateTicketRequest request, User currentUser);
    ResponseEntity<TicketResponse> getTicketById(Long id);
    ResponseEntity<TicketResponse> updateTicket(Long id, UpdateTicketRequest request, User currentUser);
    ResponseEntity<TicketResponse> uploadTicketImage(Long id, MultipartFile file, User currentUser);
    ResponseEntity<Resource> getTicketImage(Long id);
    ResponseEntity<List<TicketResponse>> filterTickets(
            Long categoryId,
            Long warehouseId,
            ETicketType type,
            ETicketStatus status,
            LocalDate startDate,
            LocalDate endDate,
            String location,
            String keyword,
            Integer limit
    );
    ResponseEntity<List<TicketResponse>> getMyTickets(User currentUser);
    ResponseEntity<TicketResponse> matchTickets(Long lostTicketId, Long foundTicketId, User currentUser);
    ResponseEntity<TicketResponse> updateTicketStatus(Long id, UpdateTicketStatusRequest request, User currentUser);
    ResponseEntity<Void> deleteTicket(Long id, User currentUser);
}
