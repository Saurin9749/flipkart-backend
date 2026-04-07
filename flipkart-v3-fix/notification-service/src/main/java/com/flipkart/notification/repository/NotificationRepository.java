package com.flipkart.notification.repository;

import com.flipkart.notification.entity.Notification;
import com.flipkart.notification.entity.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {
    Page<Notification> findByUserId(String userId, Pageable pageable);
    Page<Notification> findByStatus(NotificationStatus status, Pageable pageable);
    long countByStatus(NotificationStatus status);
}
