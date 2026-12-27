package com.claimwise.notification.service;

import com.claimwise.identity.domain.User;
import com.claimwise.notification.domain.Notification;
import com.claimwise.notification.domain.NotificationType;
import com.claimwise.notification.repository.NotificationRepository;
import com.claimwise.notification.web.NotificationResponse;
import com.claimwise.shared.exception.ApiException;
import com.claimwise.shared.web.PageResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notifyUser(User recipient, UUID claimId, NotificationType type, String title, String message) {
        if (recipient == null) {
            return;
        }
        String safeTitle = title.length() <= 160 ? title : title.substring(0, 160);
        String safeMessage = message.length() <= 600 ? message : message.substring(0, 600);
        notificationRepository.save(new Notification(recipient, claimId, type, safeTitle, safeMessage));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> listForUser(UUID userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByRecipient_IdAndReadFalseOrderByCreatedAtDesc(userId, pageable)
                : notificationRepository.findByRecipient_IdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.from(page.map(NotificationResponse::from));
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return notificationRepository.countByRecipient_IdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(UUID id, UUID userId) {
        Notification notification = notificationRepository.findByIdAndRecipient_Id(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));
        notification.markRead();
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return notificationRepository.markAllRead(userId, Instant.now());
    }
}
