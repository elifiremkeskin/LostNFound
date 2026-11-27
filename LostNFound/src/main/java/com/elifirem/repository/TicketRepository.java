package com.elifirem.repository;

import com.elifirem.entity.Ticket;
import com.elifirem.entity.enums.ETicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    Optional<Ticket> findByIdAndIsDeletedFalse(Long id);

    // Kullanıcının kendi açtığı (ve silinmemiş) ticket'ları getirmek için
    List<Ticket> findByCreatedByIdAndIsDeletedFalseOrderByCreatedAtDesc(Long userId);

    // Depo admininin kendi deposundaki (ve silinmemiş) kayıtları getirmesi için
    List<Ticket> findByWarehouseIdAndIsDeletedFalseOrderByCreatedAtDesc(Long warehouseId);

    // Duruma göre hızlı listeleme (Örn: sadece OPEN olanlar)
    List<Ticket> findByStatusAndIsDeletedFalseOrderByCreatedAtDesc(ETicketStatus status);
}
