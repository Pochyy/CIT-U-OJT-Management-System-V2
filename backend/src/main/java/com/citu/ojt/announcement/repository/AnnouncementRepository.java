package com.citu.ojt.announcement.repository;

import com.citu.ojt.announcement.domain.Announcement;
import com.citu.ojt.announcement.domain.AnnouncementAudience;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @EntityGraph(attributePaths = "author")
    @Query("""
            select a from Announcement a
            where a.audience in :audiences
              and a.publishedAt <= :now
              and (a.expiresAt is null or a.expiresAt > :now)
            order by a.publishedAt desc
            """)
    List<Announcement> findVisible(
            @Param("audiences") List<AnnouncementAudience> audiences,
            @Param("now") LocalDateTime now
    );

    @EntityGraph(attributePaths = "author")
    List<Announcement> findAllByOrderByPublishedAtDesc();
}
