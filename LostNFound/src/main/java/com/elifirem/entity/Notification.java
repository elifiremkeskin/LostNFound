package com.elifirem.entity;

import com.elifirem.entity.enums.ENotificationType;
import jakarta.persistence.*;
import lombok.*;

// Uygulama içi (in-app) bildirim. Depo bilgisi, depo daha sonra değişse bile
// bildirimin anlamı bozulmasın diye kopya (snapshot) olarak saklanır.
@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ENotificationType type;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String message;

    // Bildirimin ait olduğu alıcının kendi ilanı ve eşleşen karşı ilan (FK değil; ilan silinse de bildirim kalır)
    @Column(name = "ticket_id")
    private Long ticketId;

    @Column(name = "related_ticket_id")
    private Long relatedTicketId;

    @Column(name = "warehouse_name", length = 100)
    private String warehouseName;

    @Column(name = "warehouse_location", length = 255)
    private String warehouseLocation;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean read = false;
}
