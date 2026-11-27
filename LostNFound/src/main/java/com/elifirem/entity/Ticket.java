package com.elifirem.entity;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket extends BaseEntity {
        @Column(nullable = false, length = 150)
        private String title;

        @Column(columnDefinition = "TEXT", nullable = false)
        private String description;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 10)
        private ETicketType type;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 20)
        @Builder.Default
        private ETicketStatus status = ETicketStatus.OPEN;

        @Column(name = "event_date", nullable = false)
        private LocalDate eventDate;

        @Column(nullable = false, length = 255)
        private String location;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "category_id", nullable = false)
        private Category category;

        // Kullanıcı kayıp ilanı açarken depo seçmek zorunda olmayabilir (nullable = true)
        // Tüm @ManyToOne ilişkilerde FetchType.LAZY kullandık
        //Bu sayede bir ticket listesi çekerken veritabanına gereksiz JOIN sorguları atılmaz (N+1 problemi ve performans kaybı önlenir)
        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "warehouse_id")
        private Warehouse warehouse;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "created_by", nullable = false)
        private User createdBy;

        // Admin dışarıdan (sisteme üye olmayan) birinin talebini girerken doldurur
        @Column(name = "external_contact_info", length = 255)
        private String externalContactInfo;

        // Eşleşen karşı ticket (Örn: LOST kaydı ile FOUND kaydını birbirine bağlar)
        @OneToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "matched_ticket_id")
        private Ticket matchedTicket;

        // --- OOP İş Kuralları (Domain Logic) ---

        public void changeStatus(ETicketStatus newStatus, User requester) {
            if (this.status == ETicketStatus.RESOLVED || this.status == ETicketStatus.CLOSED) {
                throw new IllegalStateException("Tamamlanmış veya kapatılmış bir kaydın durumu değiştirilemez.");
            }

            boolean isOwner = this.createdBy.getId().equals(requester.getId());
            boolean isWarehouseAdmin = this.warehouse != null && requester.isAdminOfWarehouse(this.warehouse.getId());
            boolean isSuperAdmin = requester.isSuperAdmin();

            if (!isOwner && !isWarehouseAdmin && !isSuperAdmin) {
                throw new SecurityException("Bu kaydın durumunu güncelleme yetkiniz yok.");
            }

            // Standart kullanıcı sadece kendi kaydını RESOLVED veya CLOSED yapabilir
            if (isOwner && !isWarehouseAdmin && !isSuperAdmin) {
                if (newStatus != ETicketStatus.RESOLVED && newStatus != ETicketStatus.CLOSED) {
                    throw new SecurityException("Kullanıcılar yalnızca eşyayı bulduklarını/teslim ettiklerini (RESOLVED) veya iptal ettiklerini (CLOSED) işaretleyebilir.");
                }
            }

            this.status = newStatus;
        }
}
