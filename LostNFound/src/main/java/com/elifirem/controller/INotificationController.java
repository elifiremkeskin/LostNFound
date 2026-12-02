package com.elifirem.controller;

import com.elifirem.dto.response.NotificationResponse;
import com.elifirem.entity.User;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

public interface INotificationController {
    ResponseEntity<List<NotificationResponse>> getMyNotifications(User currentUser);
    ResponseEntity<Map<String, Long>> getUnreadCount(User currentUser);
    ResponseEntity<Void> markAsRead(Long id, User currentUser);
    ResponseEntity<Void> markAllAsRead(User currentUser);
}
