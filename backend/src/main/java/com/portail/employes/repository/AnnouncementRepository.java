package com.portail.employes.repository;

import com.portail.employes.model.Announcement;
import com.portail.employes.model.AnnouncementCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    /** Pinned first, then most recent. */
    @Query("""
            select a from Announcement a
            where (:category is null or a.category = :category)
            order by a.pinned desc, a.createdAt desc
            """)
    Page<Announcement> feed(@Param("category") AnnouncementCategory category, Pageable pageable);
}
