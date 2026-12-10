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

        // Eşleştirmeyi yapan ADMIN'in deposu (SUPER_ADMIN eşleştirdiyse null).
        // Eşleşen iki kayıtta da depo belirtilmemişse, teslim yetkisi bu deponun yöneticisine aittir.
        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "matched_by_warehouse_id")
        private Warehouse matchedByWarehouse;

        // --- OOP İş Kuralları (Domain Logic) ---

        public void changeStatus(ETicketStatus newStatus, User requester) {
            if (this.status == ETicketStatus.RESOLVED || this.status == ETicketStatus.CLOSED) {
                throw new IllegalStateException("Tamamlanmış veya kapatılmış bir kaydın durumu değiştirilemez.");
            }

            if (newStatus == ETicketStatus.RESOLVED) {
                // Teslim: yalnızca sorumlu depo yöneticisi veya SUPER_ADMIN işaretleyebilir (ilan sahibi USER dahil diğerleri yapamaz)
                if (!canBeHandedOverBy(requester)) {
                    throw new SecurityException("Eşyayı teslim edildi olarak yalnızca ilgili depo yöneticisi veya SUPER_ADMIN işaretleyebilir.");
                }
            } else if (newStatus == ETicketStatus.CLOSED) {
                // İptal (CLOSED): kayıt silinmez, yalnızca durumu değişir
                if (!canBeCancelledBy(requester)) {
                    if (requester.getRole() == ERole.ADMIN) {
                        throw new SecurityException("Yalnızca kendi deponuza ait veya deposu belirtilmemiş ilanları iptal edebilirsiniz.");
                    }
                    throw new SecurityException("Bu ilanı iptal etme yetkiniz yok.");
                }
            } else if (!requester.isSuperAdmin() && !isHandledByWarehouseAdmin(requester)) {
                throw new SecurityException("Bu kaydın durumunu güncelleme yetkiniz yok.");
            }

            this.status = newStatus;
        }

        // İptal yetkisi: SUPER_ADMIN, ilanı açan kişi, ya da ADMIN (yalnızca kendi deposuna bağlı veya hiçbir depoya bağlı olmayan ilanlar için)
        public boolean canBeCancelledBy(User requester) {
            if (requester.isSuperAdmin()) {
                return true;
            }
            if (this.createdBy.getId().equals(requester.getId())) {
                return true;
            }
            if (requester.getRole() != ERole.ADMIN) {
                return false;
            }
            return this.warehouse == null || requester.isAdminOfWarehouse(this.warehouse.getId());
        }

        // Teslim yetkisi: SUPER_ADMIN veya eşyanın (sorumlu) deposunun yöneticisi. USER teslim edemez.
        public boolean canBeHandedOverBy(User requester) {
            if (requester.isSuperAdmin()) {
                return true;
            }
            if (requester.getRole() != ERole.ADMIN) {
                return false;
            }
            Warehouse responsible = resolveHandoverWarehouse();
            return responsible != null && requester.isAdminOfWarehouse(responsible.getId());
        }

        // Teslimden sorumlu depo: önce FOUND kaydının deposu, yoksa LOST kaydının deposu,
        // ikisi de belirtilmemişse eşleştirmeyi yapan yöneticinin deposu (hiçbiri yoksa null).
        public Warehouse resolveHandoverWarehouse() {
            Ticket found = this.type == ETicketType.FOUND ? this : this.matchedTicket;
            Ticket lost = this.type == ETicketType.LOST ? this : this.matchedTicket;

            if (found != null && found.getWarehouse() != null) {
                return found.getWarehouse();
            }
            if (lost != null && lost.getWarehouse() != null) {
                return lost.getWarehouse();
            }
            return this.matchedByWarehouse;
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
