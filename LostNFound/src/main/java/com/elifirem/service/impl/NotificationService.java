package com.elifirem.service.impl;

import com.elifirem.dto.response.NotificationResponse;
import com.elifirem.entity.Notification;
import com.elifirem.entity.Ticket;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ENotificationType;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.NotificationRepository;
import com.elifirem.service.INotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService implements INotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public void notifyMatched(Ticket lostTicket, Ticket foundTicket) {
        // Eşyanın bulunduğu / teslim edileceği depo: önce bulunan eşya kaydındaki depo, yoksa kayıp kaydındaki depo.
        // İki kayıt farklı depolara ait olabilir veya hiç depo içermeyebilir; bildirim her durumda üretilir.
        Warehouse warehouse = resolveItemWarehouse(lostTicket, foundTicket);
        String place = describePlace(warehouse);

        save(lostTicket.getCreatedBy(), ENotificationType.MATCH_LOST,
                "Kayıp eşyanız için eşleşme bulundu",
                "\"" + lostTicket.getTitle() + "\" (#" + lostTicket.getId() + ") ilanınızla eşleşen bir eşya bulundu. "
                        + (warehouse != null
                        ? "Eşyanızı " + place + " adresinden teslim alabilirsiniz. "
                        : "Teslim noktası henüz belirlenmedi; lütfen depo yetkilileriyle iletişime geçin. ")
                        + "Teslim alırken kimliğinizi ve ilan numaranızı (#" + lostTicket.getId() + ") yanınızda bulundurun.",
                lostTicket, foundTicket, warehouse);

        save(foundTicket.getCreatedBy(), ENotificationType.MATCH_FOUND,
                "Bulduğunuz eşya bir kayıp ilanıyla eşleşti",
                "\"" + foundTicket.getTitle() + "\" (#" + foundTicket.getId() + ") kaydınız bir kayıp ilanıyla eşleşti. "
                        + (warehouse != null
                        ? "Lütfen eşyayı " + place + " adresine teslim edin."
                        : "Teslim noktası henüz belirlenmedi; lütfen depo yetkilileriyle iletişime geçin."),
                foundTicket, lostTicket, warehouse);
    }

    @Override
    @Transactional
    public void notifyHandedOver(Ticket lostTicket, Ticket foundTicket) {
        Warehouse warehouse = resolveItemWarehouse(lostTicket, foundTicket);

        save(lostTicket.getCreatedBy(), ENotificationType.HANDOVER_LOST,
                "Eşyanız teslim edildi",
                "\"" + lostTicket.getTitle() + "\" (#" + lostTicket.getId() + ") ilanınızla eşleşen eşya teslim edildi olarak işaretlendi.",
                lostTicket, foundTicket, warehouse);

        save(foundTicket.getCreatedBy(), ENotificationType.HANDOVER_FOUND,
                "Bulduğunuz eşya sahibine teslim edildi",
                "\"" + foundTicket.getTitle() + "\" (#" + foundTicket.getId() + ") kaydınızdaki eşya sahibine teslim edildi. Teşekkür ederiz.",
                foundTicket, lostTicket, warehouse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(User currentUser) {
        return notificationRepository.findTop50ByRecipientIdAndIsDeletedFalseOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(NotificationResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(User currentUser) {
        return notificationRepository.countByRecipientIdAndReadFalseAndIsDeletedFalse(currentUser.getId());
    }

    @Override
    @Transactional
    public void markAsRead(Long id, User currentUser) {
        // Yalnızca kendi bildirimini okundu yapabilir
        Notification n = notificationRepository.findByIdAndRecipientIdAndIsDeletedFalse(id, currentUser.getId())
                .orElseThrow(() -> new BusinessException("Bildirim bulunamadı: " + id));
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Override
    @Transactional
    public void markAllAsRead(User currentUser) {
        notificationRepository.markAllAsRead(currentUser.getId());
    }

    // --- Yardımcılar ---

    private Warehouse resolveItemWarehouse(Ticket lostTicket, Ticket foundTicket) {
        if (foundTicket.getWarehouse() != null) return foundTicket.getWarehouse();
        return lostTicket.getWarehouse();
    }

    private String describePlace(Warehouse warehouse) {
        return warehouse == null ? "" : "\"" + warehouse.getName() + "\" deposu (" + warehouse.getLocation() + ")";
    }

    private void save(User recipient, ENotificationType type, String title, String message,
                      Ticket ownTicket, Ticket relatedTicket, Warehouse warehouse) {
        notificationRepository.save(Notification.builder()
                .recipient(recipient)
                .type(type)
                .title(title)
                .message(message)
                .ticketId(ownTicket.getId())
                .relatedTicketId(relatedTicket.getId())
                .warehouseName(warehouse != null ? warehouse.getName() : null)
                .warehouseLocation(warehouse != null ? warehouse.getLocation() : null)
                .build());
    }
}
