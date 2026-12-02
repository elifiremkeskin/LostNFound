package com.elifirem.repository;

import com.elifirem.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByRecipientIdAndIsDeletedFalseOrderByCreatedAtDesc(Long recipientId);
    long countByRecipientIdAndReadFalseAndIsDeletedFalse(Long recipientId);
    Optional<Notification> findByIdAndRecipientIdAndIsDeletedFalse(Long id, Long recipientId);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Notification n SET n.read = true WHERE n.recipient.id = :userId AND n.read = false AND n.isDeleted = false")
    int markAllAsRead(@Param("userId") Long userId);
}
