package com.elifirem.service.impl;

import com.elifirem.service.ITicketService;
import com.elifirem.dto.request.CreateTicketRequest;
import com.elifirem.dto.request.UpdateTicketStatusRequest;
import com.elifirem.dto.response.TicketResponse;
import com.elifirem.entity.Category;
import com.elifirem.entity.Ticket;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ERole;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.CategoryRepository;
import com.elifirem.repository.TicketRepository;
import com.elifirem.repository.WarehouseRepository;
import com.elifirem.repository.specification.TicketSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService implements ITicketService {

    private final TicketRepository ticketRepository;
    private final CategoryRepository categoryRepository;
    private final WarehouseRepository warehouseRepository;

    @Override
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, User currentUser) {
        Category category = categoryRepository.findByIdAndIsDeletedFalse(request.categoryId())
                .orElseThrow(() -> new BusinessException("Kategori bulunamadı."));

        if (request.externalContactInfo() != null && !request.externalContactInfo().isBlank()) {
            if (currentUser.getRole() == ERole.USER) {
                throw new BusinessException("Standart kullanıcılar dış talep iletişim bilgisi giremez.");
            }
        }

        Warehouse warehouse = resolveWarehouse(request.warehouseId(), currentUser);

        Ticket ticket = Ticket.builder()
                .title(request.title())
                .description(request.description())
                .type(request.type())
                .status(ETicketStatus.OPEN)
                .eventDate(request.eventDate())
                .location(request.location())
                .category(category)
                .warehouse(warehouse)
                .createdBy(currentUser)
                .externalContactInfo(request.externalContactInfo())
                .build();

        return TicketResponse.fromEntity(ticketRepository.save(ticket));
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long id) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));
        return TicketResponse.fromEntity(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> filterTickets(
            Long categoryId,
            Long warehouseId,
            ETicketType type,
            ETicketStatus status,
            LocalDate startDate,
            LocalDate endDate,
            String location,
            String keyword
    ) {
        Specification<Ticket> spec = TicketSpecification.filterTickets(
                categoryId, warehouseId, type, status, startDate, endDate, location, keyword
        );

        return ticketRepository.findAll(spec).stream()
                .map(TicketResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getMyTickets(User currentUser) {
        return ticketRepository.findByCreatedByIdAndIsDeletedFalseOrderByCreatedAtDesc(currentUser.getId()).stream()
                .map(TicketResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public TicketResponse matchTickets(Long lostTicketId, Long foundTicketId, User currentUser) {
        if (currentUser.getRole() == ERole.USER) {
            throw new BusinessException("Eşleştirme işlemini yalnızca yöneticiler yapabilir.");
        }

        Ticket lostTicket = ticketRepository.findByIdAndIsDeletedFalse(lostTicketId)
                .orElseThrow(() -> new BusinessException("Kayıp eşya kaydı bulunamadı."));
        Ticket foundTicket = ticketRepository.findByIdAndIsDeletedFalse(foundTicketId)
                .orElseThrow(() -> new BusinessException("Bulunan eşya kaydı bulunamadı."));

        if (lostTicket.getType() != ETicketType.LOST || foundTicket.getType() != ETicketType.FOUND) {
            throw new BusinessException("Eşleştirme için bir LOST ve bir FOUND kaydı seçilmelidir.");
        }

        if (lostTicket.getStatus() != ETicketStatus.OPEN || foundTicket.getStatus() != ETicketStatus.OPEN) {
            throw new BusinessException("Yalnızca OPEN durumundaki kayıtlar eşleştirilebilir.");
        }

        if (currentUser.getRole() == ERole.ADMIN) {
            if (foundTicket.getWarehouse() == null || !currentUser.isAdminOfWarehouse(foundTicket.getWarehouse().getId())) {
                throw new BusinessException("Yalnızca kendi deponuzdaki eşyaları eşleştirebilirsiniz.");
            }
        }

        lostTicket.setMatchedTicket(foundTicket);
        lostTicket.setStatus(ETicketStatus.MATCHED);

        foundTicket.setMatchedTicket(lostTicket);
        foundTicket.setStatus(ETicketStatus.MATCHED);

        ticketRepository.save(foundTicket);
        return TicketResponse.fromEntity(ticketRepository.save(lostTicket));
    }

    @Override
    @Transactional
    public TicketResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request, User currentUser) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(ticketId)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + ticketId));

        ticket.changeStatus(request.status(), currentUser);

        if (request.status() == ETicketStatus.RESOLVED && ticket.getMatchedTicket() != null) {
            Ticket paired = ticket.getMatchedTicket();
            if (paired.getStatus() != ETicketStatus.RESOLVED) {
                paired.setStatus(ETicketStatus.RESOLVED);
                ticketRepository.save(paired);
            }
        }

        return TicketResponse.fromEntity(ticketRepository.save(ticket));
    }

    @Override
    @Transactional
    public void deleteTicket(Long id, User currentUser) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));

        // Yetki kontrolü: Sadece ilanı açan kişi veya yöneticiler silebilir
        boolean isOwner = ticket.getCreatedBy().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == ERole.ADMIN || currentUser.getRole() == ERole.SUPER_ADMIN;

        if (!isOwner && !isAdmin) {
            throw new BusinessException("Bu ilanı silme yetkiniz yok.");
        }

        ticket.setDeleted(true);
        ticketRepository.save(ticket);
    }

    private Warehouse resolveWarehouse(Long requestedWarehouseId, User currentUser) {
        if (currentUser.getRole() == ERole.ADMIN) {
            if (currentUser.getWarehouse() == null || currentUser.getWarehouse().isDeleted()) {
                throw new BusinessException("Hesabınıza tanımlı aktif bir depo bulunamadı.");
            }
            if (requestedWarehouseId != null && !currentUser.isAdminOfWarehouse(requestedWarehouseId)) {
                throw new BusinessException("Başka bir depo adına kayıt açamazsınız.");
            }
            return currentUser.getWarehouse();
        }

        if (requestedWarehouseId != null) {
            return warehouseRepository.findByIdAndIsDeletedFalse(requestedWarehouseId)
                    .orElseThrow(() -> new BusinessException("Seçilen depo bulunamadı."));
        }

        return null;
    }
}
