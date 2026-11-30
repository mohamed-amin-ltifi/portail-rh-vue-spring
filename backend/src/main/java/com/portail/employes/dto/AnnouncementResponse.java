package com.portail.employes.dto;

import com.portail.employes.model.Announcement;
import com.portail.employes.model.AnnouncementCategory;

import java.time.LocalDateTime;

public record AnnouncementResponse(Long id, String title, String content, AnnouncementCategory category, boolean pinned,
                                   String authorName, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static AnnouncementResponse from(Announcement a) {
        return new AnnouncementResponse(a.getId(), a.getTitle(), a.getContent(), a.getCategory(), a.isPinned(),
                a.getAuthorName(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
