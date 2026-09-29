package com.englishsmart.content.repository;

import com.englishsmart.content.entity.ListeningLesson;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ListeningLessonRepository extends JpaRepository<ListeningLesson, Long> {

    @Query("""
            SELECT l FROM ListeningLesson l
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(l.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.topic) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(l.transcript) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR :category = '' OR l.category = :category)
              AND (:cefrLevel IS NULL OR :cefrLevel = '' OR l.cefrLevel = :cefrLevel)
              AND (:topic IS NULL OR :topic = '' OR l.topic = :topic)
              AND (:accent IS NULL OR :accent = '' OR l.accent = :accent)
              AND (:status IS NULL OR :status = '' OR l.status = :status)
              AND ((:trash = true AND l.isDeleted = true) OR (:trash = false AND l.isDeleted = false))
            """)
    Page<ListeningLesson> findWithFilters(
            @Param("search") String search,
            @Param("category") String category,
            @Param("cefrLevel") String cefrLevel,
            @Param("topic") String topic,
            @Param("accent") String accent,
            @Param("status") String status,
            @Param("trash") boolean trash,
            Pageable pageable
    );

    @Query("""
            SELECT l FROM ListeningLesson l
            WHERE l.isDeleted = false AND l.status = 'published'
              AND (:cefrLevel IS NULL OR :cefrLevel = '' OR l.cefrLevel = :cefrLevel)
              AND (:topic IS NULL OR :topic = '' OR l.topic = :topic)
            ORDER BY l.createdAt DESC
            """)
    List<ListeningLesson> findPublishedLessons(
            @Param("cefrLevel") String cefrLevel,
            @Param("topic") String topic
    );

    @Query("SELECT DISTINCT l.topic FROM ListeningLesson l WHERE l.topic IS NOT NULL AND l.topic <> '' AND l.isDeleted = false ORDER BY l.topic ASC")
    List<String> findDistinctTopics();

    @Query("SELECT DISTINCT l.category FROM ListeningLesson l WHERE l.category IS NOT NULL AND l.category <> '' AND l.isDeleted = false ORDER BY l.category ASC")
    List<String> findDistinctCategories();

    @Query("SELECT COUNT(l) FROM ListeningLesson l WHERE l.isDeleted = true")
    long countTrash();

    @Query("SELECT COUNT(l) FROM ListeningLesson l WHERE l.isDeleted = false AND l.status = 'published'")
    long countPublished();

    @Query("SELECT COUNT(l) FROM ListeningLesson l WHERE l.isDeleted = false AND l.status = 'draft'")
    long countDraft();

    @Query("SELECT COUNT(l) FROM ListeningLesson l WHERE l.isDeleted = false AND l.status = 'review'")
    long countReview();
}
