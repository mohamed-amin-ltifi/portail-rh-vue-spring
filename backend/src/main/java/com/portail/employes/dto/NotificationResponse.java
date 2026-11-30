package com.portail.employes.dto;

import com.portail.employes.model.Notification;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, String message, String link, boolean read, LocalDateTime createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getMessage(), n.getLink(), n.isRead(), n.getCreatedAt());
    }
}
