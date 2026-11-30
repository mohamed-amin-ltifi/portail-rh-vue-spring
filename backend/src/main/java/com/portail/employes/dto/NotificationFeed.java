package com.portail.employes.dto;

import java.util.List;

public record NotificationFeed(long unreadCount, List<NotificationResponse> items) {
}
