package com.ranjan.dochelp.notification.service;

import com.ranjan.dochelp.notification.dto.NotificationDTO;
import com.ranjan.dochelp.users.entity.User;

public interface NotificationService {
    void sendEmail(NotificationDTO notificationDTO, User user);
}
