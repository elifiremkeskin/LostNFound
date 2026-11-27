package com.elifirem.controller.impl;

import com.elifirem.controller.ITicketController;
import com.elifirem.dto.request.CreateTicketRequest;
import com.elifirem.dto.request.UpdateTicketStatusRequest;
import com.elifirem.dto.response.TicketResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;
import com.elifirem.service.ITicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController implements ITicketController {

    private final ITicketService ticketService;

    @PostMapping
    @Override
    public ResponseEntity<TicketResponse> createTicket(
            @Valid @RequestBody CreateTicketRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return new ResponseEntity<>(ticketService.createTicket(request, currentUser), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Override
    public ResponseEntity<TicketResponse> getTicketById(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.getTicketById(id));
    }

    @GetMapping
    @Override
    public ResponseEntity<List<TicketResponse>> filterTickets(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) ETicketType type,
            @RequestParam(required = false) ETicketStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String keyword
    ) {
        return ResponseEntity.ok(ticketService.filterTickets(
                categoryId, warehouseId, type, status, startDate, endDate, location, keyword
        ));
    }

    @GetMapping("/my")
    @Override
    public ResponseEntity<List<TicketResponse>> getMyTickets(
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ticketService.getMyTickets(currentUser));
    }

    @PostMapping("/match")
    @Override
    public ResponseEntity<TicketResponse> matchTickets(
            @RequestParam Long lostTicketId,
            @RequestParam Long foundTicketId,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ticketService.matchTickets(lostTicketId, foundTicketId, currentUser));
    }

    @PatchMapping("/{id}/status")
    @Override
    public ResponseEntity<TicketResponse> updateTicketStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketStatusRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(ticketService.updateTicketStatus(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    @Override
    public ResponseEntity<Void> deleteTicket(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        ticketService.deleteTicket(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
