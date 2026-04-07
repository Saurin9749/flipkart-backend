package com.flipkart.notification.service;

import com.flipkart.common.dto.PagedResponse;
import com.flipkart.notification.entity.Notification;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    PagedResponse<Notification> getUserNotifications(String userId, Pageable pageable);
    PagedResponse<Notification> getAllNotifications(Pageable pageable);
    Object getNotificationStats();
}
