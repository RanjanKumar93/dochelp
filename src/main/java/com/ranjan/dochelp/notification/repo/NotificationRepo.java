package com.ranjan.dochelp.notification.repo;

import com.ranjan.dochelp.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepo extends JpaRepository<Notification, Long> {
}
