package com.elifirem.repository;

import com.elifirem.entity.Ticket;
import com.elifirem.entity.enums.ETicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    // Kullanıcının kendi açtığı ticket'ları getirmek için
    List<Ticket> findByCreatedByIdOrderByCreatedAtDesc(Long userId);

    // Depo admininin kendi deposundaki kayıtları getirmesi için
    List<Ticket> findByWarehouseIdOrderByCreatedAtDesc(Long warehouseId);

    // Duruma göre hızlı listeleme (Örn: sadece OPEN olanlar)
    List<Ticket> findByStatusOrderByCreatedAtDesc(ETicketStatus status);
}
