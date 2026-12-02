package com.elifirem.service;

import com.elifirem.dto.response.NotificationResponse;
import com.elifirem.entity.Ticket;
import com.elifirem.entity.User;

import java.util.List;

public interface INotificationService {
    // Eşleştirme: kayıp ilanı sahibine ve bulunan eşya ilanı sahibine bildirim gönderir.
    // matchedBy: eşleştirmeyi yapan kullanıcı (bulunan eşyanın deposu yoksa onun deposu kullanılır)
    void notifyMatched(Ticket lostTicket, Ticket foundTicket, User matchedBy);

    // Teslim (RESOLVED): her iki ilanın sahibine bildirim gönderir
    void notifyHandedOver(Ticket lostTicket, Ticket foundTicket);

    List<NotificationResponse> getMyNotifications(User currentUser);
    long countUnread(User currentUser);
    void markAsRead(Long id, User currentUser);
    void markAllAsRead(User currentUser);
}
