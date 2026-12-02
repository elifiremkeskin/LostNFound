package com.elifirem.entity;
import com.elifirem.entity.enums.ERole;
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

        // Yüklenen görselin (diskte) dosya adı ve içerik türü; görsel zorunlu değildir
        @Column(name = "image_path", length = 100)
        private String imagePath;

        @Column(name = "image_content_type", length = 30)
        private String imageContentType;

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
            boolean isWarehouseAdmin = isHandledByWarehouseAdmin(requester);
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

        // Depo yöneticisi yetkisi: kaydın kendi deposunun veya eşleşen karşı kaydın deposunun yöneticisi mi?
        // (Kayıp ve bulunan kayıt farklı depolara ait olabilir; her iki depo yöneticisi de işlem yapabilir.)
        // Eşleşmiş çiftte iki kayıt da depo içermiyorsa, hiçbir depo yetkisi ihlal edilmediği için herhangi bir ADMIN işlem yapabilir.
        public boolean isHandledByWarehouseAdmin(User requester) {
            if (this.warehouse != null && requester.isAdminOfWarehouse(this.warehouse.getId())) {
                return true;
            }
            if (this.matchedTicket == null) {
                return false;
            }
            Warehouse partnerWarehouse = this.matchedTicket.getWarehouse();
            if (partnerWarehouse != null && requester.isAdminOfWarehouse(partnerWarehouse.getId())) {
                return true;
            }
            return this.warehouse == null && partnerWarehouse == null && requester.getRole() == ERole.ADMIN;
        }
}
